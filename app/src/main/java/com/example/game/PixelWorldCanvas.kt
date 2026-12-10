package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class StageSkyPhase {
    DAWN,
    DAYLIGHT,
    CRIMSON_DUSK,
    MOONLIGHT_NIGHT,
    STORM_TEMPEST
}

@Composable
fun PixelWorldCanvas(
    snapshot: GameRenderSnapshot,
    modifier: Modifier = Modifier
) {
    val stageNum = snapshot.level.stageNumber
    val biome = snapshot.level.biome

    // Load only the dedicated pure-scenery 2D stage landscape for the current biome
    val activeBackdrop = when (biome) {
        BiomeId.MEROE_PYRAMIDS -> ImageBitmap.imageResource(R.drawable.img_bg_meroe_desert_1796903260324)
        BiomeId.NILE_CATARACTS -> ImageBitmap.imageResource(R.drawable.img_biome_nile_palace_1796902433071)
        BiomeId.JEBEL_MARRA -> ImageBitmap.imageResource(R.drawable.img_biome_volcano_gas_1796902436275)
        BiomeId.SUAKIN_ABYSS -> ImageBitmap.imageResource(R.drawable.img_bg_suakin_sea_1796903258917)
        BiomeId.TAKA_KASSALA -> ImageBitmap.imageResource(R.drawable.img_bg_taka_mountains_1796903259972)
        BiomeId.ETERNAL_CITADEL -> ImageBitmap.imageResource(R.drawable.img_bg_citadel_halls_1796903261321)
    }

    val skyPhase = when {
        BossType.forStage(stageNum) != null -> StageSkyPhase.STORM_TEMPEST
        else -> StageSkyPhase.entries[(stageNum - 1) % StageSkyPhase.entries.size]
    }

    val atlas = StudioSpriteBakery.getAtlas()

    Canvas(modifier = modifier.fillMaxSize()) {
        val targetViewH = 420f
        val scale = size.height / targetViewH
        val shakeX = if (snapshot.screenShake > 0.2f) sin(snapshot.worldTime * 90f) * snapshot.screenShake else 0f
        val shakeY = if (snapshot.screenShake > 0.2f) cos(snapshot.worldTime * 75f) * snapshot.screenShake * 0.7f else 0f

        // 1. Dedicated 2D Pure-Scenery Landscape Parallax + Dynamic Stage Sky/Time-of-Day Grading
        drawDynamicStageBackdrop(activeBackdrop, snapshot, biome, skyPhase, scale)

        // 2. Midground Evolving Ruins / Columns / Palm Silhouettes (0.42x parallax speed!)
        drawEvolvingMidgroundLayer(snapshot, biome, skyPhase, scale)

        // 3. Volumetric Sunbeams, Lightning Flashes, Clouds & Atmosphere Particles
        drawVolumetricAtmosphere(snapshot, biome, skyPhase, scale)

        // 4. World Transform
        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
            translate(left = -snapshot.cameraX + shakeX, top = -snapshot.cameraY + shakeY)
        }) {
            // Solid Architectural Stone Pillars & Recessed Torchlit Windows
            for (p in snapshot.platforms) {
                if (!p.isVisible) continue
                if (p.base.hasWallPillar) {
                    val pillarH = (840f - p.y).coerceAtLeast(40f)
                    val pillarW = (p.base.width - 10f).coerceAtLeast(24f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(biome.groundPrimary, biome.midCityColor, Color(0xFF0A050F)),
                            startY = p.y,
                            endY = 840f
                        ),
                        topLeft = Offset(p.x + 5f, p.y + 10f),
                        size = Size(pillarW, pillarH)
                    )
                    var sy = p.y + 42f
                    while (sy < 790f) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.24f),
                            start = Offset(p.x + 5f, sy),
                            end = Offset(p.x + 5f + pillarW, sy),
                            strokeWidth = 2f
                        )
                        sy += 34f
                    }
                    var ax = p.x + 28f
                    while (ax < p.x + p.base.width - 44f) {
                        drawRoundRect(
                            color = Color(0xFF14091E).copy(alpha = 0.78f),
                            topLeft = Offset(ax, p.y + 40f),
                            size = Size(24f, 46f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFB703).copy(alpha = 0.42f), Color.Transparent),
                                center = Offset(ax + 12f, p.y + 62f),
                                radius = 22f
                            ),
                            radius = 22f,
                            center = Offset(ax + 12f, p.y + 62f)
                        )
                        ax += 78f
                    }
                }
            }

            // World Props
            for (prop in snapshot.level.props) {
                drawWorldProp(prop, atlas, snapshot.worldTime)
            }

            // Beveled Masonry Platforms & Specialized Interactive Surfaces
            for (p in snapshot.platforms) {
                if (!p.isVisible) continue
                val shakeOff = if (p.base.type == PlatformType.CRUMBLING && p.crumbleTimer > 0f) {
                    sin(snapshot.worldTime * 70f) * 3.5f
                } else 0f
                val px = p.x + shakeOff
                val py = p.y
                val pw = p.base.width
                val ph = if (p.base.hasWallPillar) 38f else p.base.height

                when (p.base.type) {
                    PlatformType.BOUNCE_DRUM -> {
                        drawImage(
                            image = atlas.drumTile,
                            dstOffset = IntOffset(px.roundToInt(), py.roundToInt()),
                            dstSize = IntSize(pw.roundToInt().coerceAtLeast(16), ph.roundToInt().coerceAtLeast(16)),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                    PlatformType.CRUMBLING -> {
                        drawImage(
                            image = atlas.crumblingTile,
                            dstOffset = IntOffset(px.roundToInt(), py.roundToInt()),
                            dstSize = IntSize(pw.roundToInt().coerceAtLeast(16), ph.roundToInt().coerceAtLeast(16)),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                    PlatformType.DISAPPEARING -> {
                        val alpha = if (p.disappearCycle > 1.65f) 0.36f else 0.92f
                        drawImage(
                            image = atlas.movingTile,
                            dstOffset = IntOffset(px.roundToInt(), py.roundToInt()),
                            dstSize = IntSize(pw.roundToInt().coerceAtLeast(16), ph.roundToInt().coerceAtLeast(16)),
                            alpha = alpha,
                            colorFilter = ColorFilter.tint(biome.accentColor.copy(alpha = 0.45f), BlendMode.SrcAtop),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                    PlatformType.MOVING -> {
                        drawImage(
                            image = atlas.movingTile,
                            dstOffset = IntOffset(px.roundToInt(), py.roundToInt()),
                            dstSize = IntSize(pw.roundToInt().coerceAtLeast(16), ph.roundToInt().coerceAtLeast(16)),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                    else -> {
                        val tileImg = if (p.base.hasWallPillar) atlas.stoneTrimTile else atlas.stoneTile
                        val segW = 96f
                        var tx = 0f
                        while (tx < pw - 2f) {
                            val drawW = (pw - tx).coerceAtMost(segW)
                            drawImage(
                                image = tileImg,
                                dstOffset = IntOffset((px + tx).roundToInt(), py.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(8), ph.roundToInt().coerceAtLeast(16)),
                                colorFilter = ColorFilter.tint(biome.groundPrimary.copy(alpha = 0.28f), BlendMode.SrcAtop),
                                filterQuality = FilterQuality.Medium
                            )
                            tx += segW
                        }
                        drawLine(
                            color = biome.groundHighlight.copy(alpha = 0.88f),
                            start = Offset(px, py + 1.5f),
                            end = Offset(px + pw, py + 1.5f),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            // Checkpoints (Baked Sculpted Obelisks)
            for (cp in snapshot.level.checkpoints) {
                val active = snapshot.activeCheckpointId == cp.id
                drawImage(
                    image = if (active) atlas.obeliskOn else atlas.obeliskOff,
                    dstOffset = IntOffset((cp.x - 24f).roundToInt(), (cp.y - 68f).roundToInt()),
                    dstSize = IntSize(48, 70),
                    filterQuality = FilterQuality.Medium
                )
                if (active) {
                    val glowR = 34f + sin(snapshot.worldTime * 8f) * 5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(cp.x, cp.y - 56f),
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset(cp.x, cp.y - 56f)
                    )
                }
            }

            // Victory Exit Temple Pylon Arch Portal
            val bossAlive = snapshot.boss?.alive == true
            val gx = snapshot.level.goalX
            val gy = snapshot.level.goalY
            drawImage(
                image = if (bossAlive) atlas.templePortalLocked else atlas.templePortalOpen,
                dstOffset = IntOffset((gx - 42f).roundToInt(), (gy - 118f).roundToInt()),
                dstSize = IntSize(84, 120),
                filterQuality = FilterQuality.Medium
            )
            if (!bossAlive) {
                val auraR = 62f + sin(snapshot.worldTime * 6f) * 8f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(gx, gy - 58f),
                        radius = auraR
                    ),
                    radius = auraR,
                    center = Offset(gx, gy - 58f)
                )
            }

            // Breakable Clay Jars & Crates
            for (br in snapshot.breakables) {
                PixelSprites.drawBreakable(this, br)
            }

            // Friendly Commanders & Scouts
            for (npc in snapshot.level.npcs) {
                PixelSprites.drawNpc(this, npc, snapshot.worldTime)
            }

            // Hazards
            for (rt in snapshot.hazards) {
                val h = rt.hazard
                when (h.type) {
                    HazardType.LAVA_PIT -> {
                        val wave = sin(snapshot.worldTime * 5f) * 3f
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFFFF9F1C), Color(0xFFD90429), Color(0xFF4A000E)),
                                startY = rt.y,
                                endY = rt.y + h.height
                            ),
                            topLeft = Offset(rt.x, rt.y),
                            size = Size(h.width, h.height)
                        )
                        drawLine(
                            color = Color(0xFFFFEA70),
                            start = Offset(rt.x, rt.y + 3f + wave),
                            end = Offset(rt.x + h.width, rt.y + 3f - wave),
                            strokeWidth = 4f
                        )
                    }
                    HazardType.SPIKE_UP, HazardType.POPUP_SPIKE -> {
                        if (!rt.active) {
                            drawRoundRect(
                                color = Color(0xFFFF2A5F).copy(alpha = 0.5f),
                                topLeft = Offset(rt.x, rt.y + h.height - 5f),
                                size = Size(h.width, 5f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        } else {
                            drawSculptedSpikes(rt.x, rt.y, h.width, h.height, h.type == HazardType.POPUP_SPIKE)
                        }
                    }
                    HazardType.SAW_BLADE -> {
                        val cx = rt.x + h.width / 2f
                        val cy = rt.y + h.height / 2f
                        val rad = h.width * 0.48f
                        rotate(degrees = snapshot.worldTime * 380f, pivot = Offset(cx, cy)) {
                            for (t in 0 until 8) {
                                val ang = (t * 45.0) * Math.PI / 180.0
                                val tx = cx + (cos(ang) * rad * 1.15f).toFloat()
                                val ty = cy + (sin(ang) * rad * 1.15f).toFloat()
                                drawLine(Color(0xFFE5E5E5), Offset(cx, cy), Offset(tx, ty), strokeWidth = 5.5f, cap = StrokeCap.Round)
                            }
                            drawCircle(Color(0xFFADB5BD), radius = rad * 0.78f, center = Offset(cx, cy))
                            drawCircle(Color(0xFFE63946), radius = rad * 0.34f, center = Offset(cx, cy))
                            drawCircle(Color(0xFF1A0D25), radius = rad * 0.16f, center = Offset(cx, cy))
                        }
                    }
                    HazardType.TOXIC_GAS -> {
                        val ventY = h.y + h.height - 12f
                        drawRoundRect(
                            color = Color(0xFF2B2D42),
                            topLeft = Offset(h.x + 6f, ventY),
                            size = Size(h.width - 12f, 12f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawLine(biome.gasColor, Offset(h.x + 12f, ventY + 4f), Offset(h.x + h.width - 12f, ventY + 4f), strokeWidth = 4f, cap = StrokeCap.Round)
                        if (rt.active) {
                            val shimmer = sin(snapshot.worldTime * 8f + h.phase) * 7f
                            val midX = h.x + h.width * 0.5f
                            for (puff in 0..3) {
                                val py = h.y + h.height * (0.22f + puff * 0.2f)
                                val r = (24f + puff * 4f) + shimmer * (if (puff % 2 == 0) 0.5f else -0.4f)
                                val ox = midX + sin(snapshot.worldTime * 4f + puff * 1.4f) * 8f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(biome.gasColor.copy(alpha = 0.55f), biome.gasColor.copy(alpha = 0.12f), Color.Transparent),
                                        center = Offset(ox, py),
                                        radius = r * 1.4f
                                    ),
                                    radius = r * 1.4f,
                                    center = Offset(ox, py)
                                )
                            }
                        } else {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(biome.gasColor.copy(alpha = 0.32f), Color.Transparent),
                                    center = Offset(h.x + h.width * 0.5f, ventY - 8f),
                                    radius = 18f
                                ),
                                radius = 18f,
                                center = Offset(h.x + h.width * 0.5f, ventY - 8f)
                            )
                        }
                    }
                    HazardType.PENDULUM_AXE -> {
                        val pivot = Offset(h.x, h.y)
                        val bladeCenter = Offset(rt.x + 18f, rt.y + 18f)
                        drawCircle(Color(0xFFFFC83D), radius = 7f, center = pivot)
                        drawLine(Color(0xFF495057), start = pivot, end = bladeCenter, strokeWidth = 5f)
                        rotate(degrees = Math.toDegrees(rt.angleRad.toDouble()).toFloat(), pivot = bladeCenter) {
                            val axe = Path().apply {
                                moveTo(bladeCenter.x - 24f, bladeCenter.y - 6f)
                                quadraticTo(bladeCenter.x, bladeCenter.y + 24f, bladeCenter.x + 24f, bladeCenter.y - 6f)
                                quadraticTo(bladeCenter.x, bladeCenter.y + 4f, bladeCenter.x - 24f, bladeCenter.y - 6f)
                                close()
                            }
                            drawPath(axe, Color(0xFFE5E5E5))
                            drawPath(axe, Color(0xFF1A0D25), style = Stroke(width = 2.2f))
                            drawCircle(Color(0xFFE63946), radius = 4.5f, center = bladeCenter)
                        }
                    }
                }
            }

            // Collectibles
            for (c in snapshot.collectibles) {
                if (c.id in snapshot.collectedIds) continue
                val bob = sin(snapshot.worldTime * 5f + c.id) * 4f
                PixelSprites.drawCollectible(this, c.type, c.x - 13f, c.y - 13f + bob, 26f)
            }

            // Smart Enemies
            for (e in snapshot.enemies) {
                if (!e.alive) continue
                PixelSprites.drawEnemy(this, e, snapshot.worldTime)
                if (e.hp < e.maxHp) {
                    val ratio = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                    drawRoundRect(Color.Black.copy(alpha = 0.75f), Offset(e.x, e.y - 12f), Size(e.w, 6f), CornerRadius(3f, 3f))
                    drawRoundRect(Color(0xFFE63946), Offset(e.x + 1f, e.y - 11f), Size((e.w - 2f) * ratio, 4f), CornerRadius(2f, 2f))
                }
            }

            // Towering Boss
            snapshot.boss?.let { b ->
                if (b.alive) {
                    PixelSprites.drawBoss(
                        scope = this,
                        bossType = b.type,
                        x = b.x,
                        y = b.y,
                        w = b.w,
                        h = b.h,
                        facingRight = b.facingRight,
                        enraged = b.hp <= b.maxHp / 2,
                        isWindingUp = b.isWindingUp,
                        hitFlash = b.hitFlash,
                        animTime = snapshot.worldTime
                    )
                }
            }

            // Dash Afterimages
            for (a in snapshot.afterImages) {
                PixelSprites.drawHero(
                    scope = this,
                    x = a.x,
                    y = a.y,
                    w = snapshot.playerW,
                    h = snapshot.playerH,
                    facingRight = a.facingRight,
                    isGrounded = false,
                    isWallSliding = false,
                    isDashing = true,
                    animTime = snapshot.worldTime,
                    isMoving = false,
                    alpha = (a.life * 2.2f).coerceIn(0f, 0.42f)
                )
            }

            // Hero Assassin-Warrior
            if (!snapshot.isDeadOverlay) {
                val blinkAlpha = if (snapshot.invulnTimer > 0f && ((snapshot.worldTime * 22f).toInt() % 2 == 0)) 0.45f else 1f
                if (snapshot.shieldHits > 0) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(snapshot.playerX + snapshot.playerW / 2f, snapshot.playerY + snapshot.playerH / 2f),
                            radius = snapshot.playerH * 0.65f
                        ),
                        radius = snapshot.playerH * 0.65f,
                        center = Offset(snapshot.playerX + snapshot.playerW / 2f, snapshot.playerY + snapshot.playerH / 2f)
                    )
                }
                PixelSprites.drawHero(
                    scope = this,
                    x = snapshot.playerX,
                    y = snapshot.playerY,
                    w = snapshot.playerW,
                    h = snapshot.playerH,
                    facingRight = snapshot.facingRight,
                    isGrounded = snapshot.isGrounded,
                    isWallSliding = snapshot.isWallSliding,
                    isDashing = snapshot.isDashing,
                    animTime = snapshot.worldTime,
                    isMoving = snapshot.isMoving,
                    alpha = blinkAlpha,
                    spearSwingProgress = (snapshot.spearSwingTimer / 0.22f).coerceIn(0f, 1f)
                )
            }

            // Glowing Energy Projectiles
            for (pr in snapshot.projectiles) {
                val pcx = pr.x + pr.w / 2f
                val pcy = pr.y + pr.h / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pr.color.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(pcx, pcy),
                        radius = pr.w.coerceAtLeast(pr.h) * 1.25f
                    ),
                    radius = pr.w.coerceAtLeast(pr.h) * 1.25f,
                    center = Offset(pcx, pcy)
                )
                drawRoundRect(pr.color, Offset(pr.x, pr.y), Size(pr.w, pr.h), CornerRadius(6f, 6f))
                drawCircle(Color.White, radius = (pr.h * 0.26f).coerceAtLeast(2f), center = Offset(pcx, pcy))
            }

            // Luminous Spark & Dust Particles
            for (pt in snapshot.particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = pt.color.copy(alpha = alpha),
                    radius = pt.size * 0.65f,
                    center = Offset(pt.x, pt.y)
                )
            }
        }

        // 5. Cinematic Vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.34f)),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.width * 0.74f
            ),
            size = size
        )
    }
}

private fun DrawScope.drawDynamicStageBackdrop(
    backdrop: ImageBitmap,
    snapshot: GameRenderSnapshot,
    biome: BiomeId,
    skyPhase: StageSkyPhase,
    scale: Float
) {
    val imgRatio = backdrop.width.toFloat() / backdrop.height.toFloat().coerceAtLeast(1f)
    val tileH = size.height
    val tileW = tileH * imgRatio
    // Each stage also starts at a slightly shifted scenic composition slice so consecutive levels look fresh
    val stageOffsetShift = ((snapshot.level.stageNumber * 173f) % tileW)
    val scroll = snapshot.cameraX * 0.18f * scale + stageOffsetShift
    val firstTileIndex = floor((scroll / tileW).toDouble()).toInt()

    val phaseTint: Color? = when (skyPhase) {
        StageSkyPhase.DAWN -> Color(0xFFFFB77A).copy(alpha = 0.14f)
        StageSkyPhase.DAYLIGHT -> null
        StageSkyPhase.CRIMSON_DUSK -> Color(0xFFB51742).copy(alpha = 0.20f)
        StageSkyPhase.MOONLIGHT_NIGHT -> Color(0xFF0A1D4E).copy(alpha = 0.38f)
        StageSkyPhase.STORM_TEMPEST -> Color(0xFF280B3B).copy(alpha = 0.32f)
    }
    val filter = phaseTint?.let { ColorFilter.tint(it, BlendMode.SrcOver) }

    for (idx in (firstTileIndex - 1)..(firstTileIndex + 2)) {
        val drawX = idx * tileW - scroll
        if (drawX + tileW < -10f || drawX > size.width + 10f) continue
        val flip = abs(idx) % 2 == 1
        if (flip) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(drawX + tileW / 2f, tileH / 2f)) {
                drawImage(
                    image = backdrop,
                    dstOffset = IntOffset(drawX.roundToInt(), 0),
                    dstSize = IntSize(tileW.roundToInt() + 2, tileH.roundToInt()),
                    colorFilter = filter,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = backdrop,
                dstOffset = IntOffset(drawX.roundToInt(), 0),
                dstSize = IntSize(tileW.roundToInt() + 2, tileH.roundToInt()),
                colorFilter = filter,
                filterQuality = FilterQuality.Medium
            )
        }
    }

    // Dynamic Time-of-Day Celestial Overlay (Stars + Crescent Moon at night, or Rising Sun at dawn)
    when (skyPhase) {
        StageSkyPhase.MOONLIGHT_NIGHT -> {
            for (s in 0..22) {
                val sx = ((s * 137 + snapshot.level.stageNumber * 41) % 100) / 100f * size.width
                val sy = ((s * 73) % 42) / 100f * size.height
                val twinkle = 0.35f + 0.65f * abs(sin(snapshot.worldTime * 2.4f + s))
                drawCircle(Color.White.copy(alpha = twinkle), radius = 1.6f * scale, center = Offset(sx, sy))
            }
            val moonCenter = Offset(size.width * 0.80f, size.height * 0.20f)
            drawCircle(Color(0xFF72EFDD).copy(alpha = 0.18f), radius = 48f * scale, center = moonCenter)
            drawCircle(Color(0xFFF0F9FF).copy(alpha = 0.92f), radius = 20f * scale, center = moonCenter)
            drawCircle(Color(0xFF0A1D4E).copy(alpha = 0.88f), radius = 17f * scale, center = Offset(moonCenter.x + 7f * scale, moonCenter.y - 3f * scale))
        }
        StageSkyPhase.DAWN -> {
            val sunPos = Offset(size.width * 0.24f, size.height * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD166).copy(alpha = 0.32f), Color.Transparent),
                    center = sunPos,
                    radius = 120f * scale
                ),
                radius = 120f * scale,
                center = sunPos
            )
        }
        else -> Unit
    }

    // Subtle lower horizon atmospheric haze so platforms pop cleanly against detailed backgrounds
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                biome.midCityColor.copy(alpha = 0.36f)
            ),
            startY = size.height * 0.55f,
            endY = size.height
        ),
        topLeft = Offset(0f, size.height * 0.55f),
        size = Size(size.width, size.height * 0.45f)
    )
}

/**
 * Distinct mid-layer silhouettes that scroll faster (0.38x) than the far backdrop,
 * varying their architectural motif per stage!
 */
private fun DrawScope.drawEvolvingMidgroundLayer(
    snapshot: GameRenderSnapshot,
    biome: BiomeId,
    skyPhase: StageSkyPhase,
    scale: Float
) {
    val motif = snapshot.level.stageNumber % 3
    val midShift = (snapshot.cameraX * 0.38f) % 260f
    val baseY = size.height * 0.96f
    val silColor = when (skyPhase) {
        StageSkyPhase.MOONLIGHT_NIGHT -> Color(0xFF071126).copy(alpha = 0.62f)
        StageSkyPhase.CRIMSON_DUSK -> Color(0xFF2B0A1E).copy(alpha = 0.52f)
        else -> biome.midCityColor.copy(alpha = 0.48f)
    }

    for (i in -1..6) {
        val sx = (i * 260f - midShift) * scale
        when (motif) {
            0 -> {
                // Distant Sandstone Aqueduct / Colonnade Arches
                val h = (65f + ((i * 29) % 35)) * scale
                drawRect(silColor, Offset(sx, baseY - h), Size(22f * scale, h + 20f))
                drawRect(silColor, Offset(sx + 100f * scale, baseY - h), Size(22f * scale, h + 20f))
                drawRect(silColor, Offset(sx - 6f * scale, baseY - h - 10f * scale), Size(134f * scale, 12f * scale))
            }
            1 -> {
                // Fortified Battlement Watchtowers with tiny warm torch slits
                val h = (78f + ((i * 37) % 45)) * scale
                val w = 88f * scale
                drawRect(silColor, Offset(sx, baseY - h), Size(w, h + 20f))
                drawRect(silColor, Offset(sx + 8f * scale, baseY - h - 10f * scale), Size(16f * scale, 10f * scale))
                drawRect(silColor, Offset(sx + w - 24f * scale, baseY - h - 10f * scale), Size(16f * scale, 10f * scale))
                drawCircle(biome.accentColor.copy(alpha = 0.45f), radius = 3.5f * scale, center = Offset(sx + w * 0.5f, baseY - h * 0.6f))
            }
            else -> {
                // Distant Steep Temple Obelisks & Desert Ridge
                val h = (84f + ((i * 43) % 48)) * scale
                val p = Path().apply {
                    moveTo(sx, baseY + 20f)
                    lineTo(sx + 38f * scale, baseY - h)
                    lineTo(sx + 76f * scale, baseY + 20f)
                    close()
                }
                drawPath(p, silColor)
            }
        }
    }
}

private fun DrawScope.drawVolumetricAtmosphere(
    snapshot: GameRenderSnapshot,
    biome: BiomeId,
    skyPhase: StageSkyPhase,
    scale: Float
) {
    // 1. Drifting Translucent High-Altitude Clouds
    val cloudAlpha = if (skyPhase == StageSkyPhase.STORM_TEMPEST) 0.16f else 0.09f
    for (c in 0..4) {
        val cw = (160f + c * 32f) * scale
        val cx = (((c * 240f + snapshot.worldTime * (12f + c * 3f)) % (size.width + cw)) - cw * 0.5f)
        val cy = size.height * (0.14f + (c % 3) * 0.09f)
        drawOval(
            color = Color.White.copy(alpha = cloudAlpha),
            topLeft = Offset(cx, cy),
            size = Size(cw, 26f * scale)
        )
    }

    // 2. Diagonal Sunbeams (Dawn / Daylight / Dusk)
    if (skyPhase == StageSkyPhase.DAWN || skyPhase == StageSkyPhase.DAYLIGHT || skyPhase == StageSkyPhase.CRIMSON_DUSK) {
        val rayColor = biome.accentColor.copy(alpha = 0.07f)
        for (r in 0..2) {
            val rx = size.width * (0.18f + r * 0.30f) + sin(snapshot.worldTime * 0.4f + r) * 18f
            val beam = Path().apply {
                moveTo(rx, 0f)
                lineTo(rx + 95f * scale, 0f)
                lineTo(rx - 40f * scale, size.height)
                lineTo(rx - 155f * scale, size.height)
                close()
            }
            drawPath(beam, rayColor)
        }
    }

    // 3. Occasional Atmospheric Storm Lightning Flash
    if (skyPhase == StageSkyPhase.STORM_TEMPEST) {
        val cycle = (snapshot.worldTime * 0.65f) % 4.5f
        if (cycle < 0.12f) {
            drawRect(Color(0xFFE0AAFF).copy(alpha = 0.18f), size = size)
        }
    }

    // 4. Drifting Foreground Dust / Embers / Toxic Spores
    val moteColor = when {
        biome.hasEmbers -> Color(0xFFFF9F1C)
        biome.hasToxicGas -> biome.gasColor
        else -> Color(0xFFFFE599)
    }
    for (m in 0..16) {
        val speed = 18f + (m % 5) * 9f
        val mx = ((m * 97f + snapshot.worldTime * speed * (if (biome.hasWind) 2.2f else 1f)) % size.width.coerceAtLeast(1f))
        val my = ((m * 61f + sin(snapshot.worldTime * 1.4f + m) * 28f + size.height) % size.height.coerceAtLeast(1f))
        val alpha = 0.22f + 0.30f * abs(sin(snapshot.worldTime * 2.2f + m))
        drawCircle(moteColor.copy(alpha = alpha), radius = (1.6f + (m % 3) * 0.8f) * scale, center = Offset(mx, my))
    }

    // 5. Low Ground Fog / Gas Haze Band
    if (biome.hasToxicGas || biome.hasWind || skyPhase == StageSkyPhase.STORM_TEMPEST) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, biome.gasColor.copy(alpha = 0.14f)),
                startY = size.height * 0.72f,
                endY = size.height
            ),
            topLeft = Offset(0f, size.height * 0.72f),
            size = Size(size.width, size.height * 0.28f)
        )
    }
}

private fun DrawScope.drawWorldProp(
    prop: LevelProp,
    atlas: StudioSpriteBakery.BakedAtlas,
    worldTime: Float
) {
    val x = prop.x
    val y = prop.y
    val s = prop.scale
    when (prop.type) {
        PropType.MUD_HOUSE -> {
            val w = (96f * s).roundToInt()
            val h = (82f * s).roundToInt()
            drawImage(
                image = atlas.mudHouse,
                dstOffset = IntOffset(x.roundToInt(), y.roundToInt() - h),
                dstSize = IntSize(w, h),
                filterQuality = FilterQuality.Medium
            )
        }
        PropType.PALACE_ARCH -> {
            val w = (88f * s).roundToInt()
            val h = (112f * s).roundToInt()
            drawImage(
                image = atlas.palaceArch,
                dstOffset = IntOffset((x - w / 2f).roundToInt(), y.roundToInt() - h),
                dstSize = IntSize(w, h),
                filterQuality = FilterQuality.Medium
            )
        }
        PropType.PALM_TREE -> {
            val sway = sin(worldTime * 2.3f + prop.id) * 7f
            val trunk = Path().apply {
                moveTo(x - 5f * s, y)
                quadraticTo(x + sway * 0.25f, y - 42f * s, x + sway * 0.5f - 3f * s, y - 84f * s)
                lineTo(x + sway * 0.5f + 3f * s, y - 84f * s)
                quadraticTo(x + sway * 0.25f + 7f * s, y - 42f * s, x + 5f * s, y)
                close()
            }
            drawPath(trunk, Color(0xFF6B3E26))
            val top = Offset(x + sway * 0.5f, y - 84f * s)
            for (ang in listOf(-40f, -12f, 16f, 44f, 136f, 164f, 192f, 220f)) {
                val rad = Math.toRadians(ang.toDouble())
                val endX = top.x + (cos(rad) * 38f * s).toFloat() + sway * 0.35f
                val endY = top.y + (sin(rad) * 20f * s).toFloat() + 8f
                val frond = Path().apply {
                    moveTo(top.x, top.y)
                    quadraticTo((top.x + endX) / 2f, top.y - 10f * s, endX, endY)
                    quadraticTo((top.x + endX) / 2f, top.y + 2f * s, top.x, top.y)
                    close()
                }
                drawPath(frond, Color(0xFF2D6A4F))
            }
        }
        PropType.TORCH_BRAZIER -> {
            drawRoundRect(Color(0xFF3E2723), Offset(x - 6f, y - 36f * s), Size(12f, 36f * s), CornerRadius(3f, 3f))
            drawRoundRect(Color(0xFFFFC83D), Offset(x - 11f, y - 41f * s), Size(22f, 7f), CornerRadius(3f, 3f))
            val flicker = sin(worldTime * 16f + prop.id) * 4f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF9F1C).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(x, y - 48f * s),
                    radius = 38f * s
                ),
                radius = 38f * s,
                center = Offset(x, y - 48f * s)
            )
            drawCircle(Color(0xFFFF6B35), radius = (9f + flicker * 0.3f) * s, center = Offset(x, y - 47f * s))
            drawCircle(Color(0xFFFFEA70), radius = 4.5f * s, center = Offset(x, y - 48f * s))
        }
        PropType.WAR_BANNER -> {
            drawLine(Color(0xFFD4A373), Offset(x, y), Offset(x, y - 82f * s), strokeWidth = 4f, cap = StrokeCap.Round)
            val sway = sin(worldTime * 4.5f + prop.id) * 5f
            val flag = Path().apply {
                moveTo(x + 2f, y - 78f * s)
                quadraticTo(x + 16f * s, y - 74f * s + sway * 0.4f, x + 32f * s + sway, y - 68f * s)
                lineTo(x + 26f * s + sway, y - 44f * s)
                quadraticTo(x + 14f * s, y - 48f * s + sway * 0.4f, x + 2f, y - 48f * s)
                close()
            }
            drawPath(flag, Color(0xFFE63946))
            drawCircle(Color(0xFFFFC83D), radius = 5f * s, center = Offset(x + 14f * s, y - 62f * s))
        }
        PropType.KUSH_OBELISK -> {
            val w = (40f * s).roundToInt()
            val h = (68f * s).roundToInt()
            drawImage(
                image = atlas.obeliskOff,
                dstOffset = IntOffset((x - w / 2f).roundToInt(), y.roundToInt() - h),
                dstSize = IntSize(w, h),
                filterQuality = FilterQuality.Medium
            )
        }
    }
}

private fun DrawScope.drawSculptedSpikes(x: Float, y: Float, w: Float, h: Float, isPopup: Boolean) {
    val count = (w / 14f).toInt().coerceAtLeast(2)
    val toothW = w / count
    val tipColor = if (isPopup) Color(0xFFFF2A5F) else Color(0xFFE5E5E5)
    val shadeColor = if (isPopup) Color(0xFF9E002B) else Color(0xFF6C757D)
    for (i in 0 until count) {
        val sx = x + i * toothW
        val leftFace = Path().apply {
            moveTo(sx + 1f, y + h)
            lineTo(sx + toothW * 0.5f, y)
            lineTo(sx + toothW * 0.5f, y + h)
            close()
        }
        val rightFace = Path().apply {
            moveTo(sx + toothW * 0.5f, y)
            lineTo(sx + toothW - 1f, y + h)
            lineTo(sx + toothW * 0.5f, y + h)
            close()
        }
        drawPath(leftFace, tipColor)
        drawPath(rightFace, shadeColor)
    }
}
