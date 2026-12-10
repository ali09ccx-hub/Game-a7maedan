package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PixelWorldCanvas(
    snapshot: GameRenderSnapshot,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val biome = snapshot.level.biome
        val targetViewH = 480f
        val scale = size.height / targetViewH
        val shakeX = if (snapshot.screenShake > 0.2f) sin(snapshot.worldTime * 90f) * snapshot.screenShake else 0f
        val shakeY = if (snapshot.screenShake > 0.2f) cos(snapshot.worldTime * 75f) * snapshot.screenShake * 0.7f else 0f

        // 1. Sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(biome.skyTop, biome.skyBottom)
            ),
            size = size
        )

        // 2. Parallax Pixel Celestial Body & Silhouettes
        drawBiomeBackground(snapshot, biome, scale)

        // 3. World Transform
        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
            translate(left = -snapshot.cameraX + shakeX, top = -snapshot.cameraY + shakeY)
        }) {
            // Checkpoints (Incense Braziers)
            for (cp in snapshot.level.checkpoints) {
                val active = snapshot.activeCheckpointId == cp.id
                drawRect(
                    color = Color(0xFF5C4033),
                    topLeft = Offset(cp.x - 10f, cp.y - 26f),
                    size = Size(20f, 26f)
                )
                drawRect(
                    color = if (active) Color(0xFFFFC83D) else Color(0xFF8D99AE),
                    topLeft = Offset(cp.x - 14f, cp.y - 32f),
                    size = Size(28f, 8f)
                )
                if (active) {
                    val flameH = 12f + sin(snapshot.worldTime * 14f) * 4f
                    drawRect(
                        color = Color(0xFF00E5FF),
                        topLeft = Offset(cp.x - 6f, cp.y - 32f - flameH),
                        size = Size(12f, flameH)
                    )
                }
            }

            // Victory Exit Portal
            val bossAlive = snapshot.boss?.alive == true
            val gx = snapshot.level.goalX
            val gy = snapshot.level.goalY
            drawRect(
                color = if (bossAlive) Color(0xFF3C2A4D) else Color(0xFFFFC83D),
                topLeft = Offset(gx - 22f, gy - 68f),
                size = Size(44f, 68f)
            )
            drawRect(
                color = if (bossAlive) Color(0xFF1F142B) else Color(0xFF00E5FF),
                topLeft = Offset(gx - 14f, gy - 58f),
                size = Size(28f, 58f)
            )
            if (!bossAlive) {
                val pulse = 6f + sin(snapshot.worldTime * 8f) * 3f
                drawRect(
                    color = Color.White.copy(alpha = 0.7f),
                    topLeft = Offset(gx - pulse / 2f, gy - 36f),
                    size = Size(pulse, 22f)
                )
            }

            // Platforms
            for (p in snapshot.platforms) {
                if (!p.isVisible) continue
                val shakeOff = if (p.base.type == PlatformType.CRUMBLING && p.crumbleTimer > 0f) {
                    sin(snapshot.worldTime * 70f) * 3.5f
                } else 0f
                val px = p.x + shakeOff
                val py = p.y
                val pw = p.base.width
                val ph = p.base.height

                when (p.base.type) {
                    PlatformType.BOUNCE_DRUM -> {
                        // Sudanese Daluka Bounce Drum
                        drawRect(Color(0xFF6B3E26), Offset(px, py + 6f), Size(pw, ph - 6f))
                        drawRect(Color(0xFFFFC83D), Offset(px, py), Size(pw, 8f))
                        drawRect(Color(0xFFE63946), Offset(px + 8f, py + 10f), Size(pw - 16f, 6f))
                    }
                    PlatformType.CRUMBLING -> {
                        drawRect(Color(0xFF8C5A3C), Offset(px, py), Size(pw, ph))
                        drawRect(Color(0xFFD4A373), Offset(px, py), Size(pw, 6f))
                        // Pixel crack lines
                        drawRect(Color(0xFF2B1810), Offset(px + pw * 0.3f, py + 6f), Size(3f, ph - 6f))
                        drawRect(Color(0xFF2B1810), Offset(px + pw * 0.65f, py + 4f), Size(3f, ph - 4f))
                    }
                    PlatformType.DISAPPEARING -> {
                        val alpha = if (p.disappearCycle > 1.65f) 0.45f else 0.88f
                        drawRect(biome.accentColor.copy(alpha = alpha), Offset(px, py), Size(pw, ph))
                        drawRect(Color.White.copy(alpha = alpha), Offset(px, py), Size(pw, 4f))
                    }
                    PlatformType.MOVING -> {
                        drawRect(Color(0xFF3E2C59), Offset(px, py), Size(pw, ph))
                        drawRect(Color(0xFF00E5FF), Offset(px, py), Size(pw, 6f))
                    }
                    else -> {
                        drawRect(biome.groundPrimary, Offset(px, py), Size(pw, ph))
                        drawRect(biome.groundHighlight, Offset(px, py), Size(pw, 7f))
                        // Subtle pixel brick lines
                        var bx = px + 24f
                        while (bx < px + pw - 8f) {
                            drawRect(Color.Black.copy(alpha = 0.22f), Offset(bx, py + 12f), Size(3f, 14f))
                            bx += 32f
                        }
                    }
                }
            }

            // Hazards
            for ((h, pos) in snapshot.hazards) {
                val (hx, hy) = pos
                when (h.type) {
                    HazardType.LAVA_PIT -> {
                        val wave = sin(snapshot.worldTime * 5f) * 3f
                        drawRect(Color(0xFFC1121F), Offset(hx, hy), Size(h.width, h.height))
                        drawRect(Color(0xFFFF9F1C), Offset(hx, hy + wave), Size(h.width, 6f))
                    }
                    HazardType.SPIKE_UP, HazardType.POPUP_SPIKE -> {
                        if (h.type == HazardType.POPUP_SPIKE && !snapshot.hazardPopupActive) {
                            // Subtle warning plate
                            drawRect(Color(0xFFFF2A5F).copy(alpha = 0.45f), Offset(hx, hy + h.height - 4f), Size(h.width, 4f))
                        } else {
                            drawPixelSpikes(hx, hy, h.width, h.height, h.type == HazardType.POPUP_SPIKE)
                        }
                    }
                    HazardType.SAW_BLADE -> {
                        val cx = hx + h.width / 2f
                        val cy = hy + h.height / 2f
                        rotate(degrees = snapshot.worldTime * 360f, pivot = Offset(cx, cy)) {
                            drawRect(Color(0xFFE5E5E5), Offset(hx + 3f, hy + 3f), Size(h.width - 6f, h.height - 6f))
                            drawRect(Color(0xFFE63946), Offset(cx - 5f, cy - 5f), Size(10f, 10f))
                        }
                    }
                }
            }

            // Collectibles
            for (c in snapshot.collectibles) {
                if (c.id in snapshot.collectedIds) continue
                val bob = sin(snapshot.worldTime * 5f + c.id) * 4f
                PixelSprites.drawCollectible(this, c.type, c.x - 11f, c.y - 11f + bob, 22f)
            }

            // Enemies
            for (e in snapshot.enemies) {
                if (!e.alive) continue
                PixelSprites.drawEnemy(
                    scope = this,
                    type = e.type,
                    x = e.x,
                    y = e.y,
                    w = e.w,
                    h = e.h,
                    facingRight = e.dir >= 0f,
                    hitFlash = e.hitFlash
                )
                if (e.hp < e.maxHp) {
                    val ratio = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                    drawRect(Color.Black, Offset(e.x, e.y - 8f), Size(e.w, 4f))
                    drawRect(Color(0xFFE63946), Offset(e.x, e.y - 8f), Size(e.w * ratio, 4f))
                }
            }

            // Boss
            snapshot.boss?.let { b ->
                if (b.alive) {
                    val enraged = b.hp <= b.maxHp / 2
                    PixelSprites.drawBoss(
                        scope = this,
                        bossType = b.type,
                        x = b.x,
                        y = b.y,
                        w = b.w,
                        h = b.h,
                        facingRight = b.facingRight,
                        enraged = enraged,
                        hitFlash = b.hitFlash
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
                    isDashing = true,
                    animTime = snapshot.worldTime,
                    isMoving = false,
                    alpha = (a.life * 2.5f).coerceIn(0f, 0.45f)
                )
            }

            // Hero Player
            if (!snapshot.isDeadOverlay) {
                val blinkAlpha = if (snapshot.invulnTimer > 0f && ((snapshot.worldTime * 22f).toInt() % 2 == 0)) 0.45f else 1f
                if (snapshot.shieldHits > 0) {
                    drawRect(
                        color = Color(0xFF00E5FF).copy(alpha = 0.18f),
                        topLeft = Offset(snapshot.playerX - 5f, snapshot.playerY - 4f),
                        size = Size(snapshot.playerW + 10f, snapshot.playerH + 8f)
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
                    isDashing = snapshot.isDashing,
                    animTime = snapshot.worldTime,
                    isMoving = snapshot.isMoving,
                    alpha = blinkAlpha,
                    spearSwingProgress = (snapshot.spearSwingTimer / 0.20f).coerceIn(0f, 1f)
                )
            }

            // Projectiles
            for (pr in snapshot.projectiles) {
                drawRect(pr.color, Offset(pr.x, pr.y), Size(pr.w, pr.h))
                drawRect(Color.White, Offset(pr.x + 2f, pr.y + 2f), Size((pr.w - 4f).coerceAtLeast(2f), (pr.h - 4f).coerceAtLeast(2f)))
            }

            // Pixel Particles
            for (pt in snapshot.particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawRect(
                    color = pt.color.copy(alpha = alpha),
                    topLeft = Offset(pt.x, pt.y),
                    size = Size(pt.size, pt.size)
                )
            }
        }
    }
}

private fun DrawScope.drawBiomeBackground(
    snapshot: GameRenderSnapshot,
    biome: BiomeId,
    scale: Float
) {
    // Pixel sun / moon
    val sunSize = 54f * scale
    drawRect(
        color = biome.accentColor.copy(alpha = 0.22f),
        topLeft = Offset(size.width * 0.72f - 10f, size.height * 0.14f - 10f),
        size = Size(sunSize + 20f, sunSize + 20f)
    )
    drawRect(
        color = biome.accentColor.copy(alpha = 0.85f),
        topLeft = Offset(size.width * 0.72f, size.height * 0.14f),
        size = Size(sunSize, sunSize)
    )

    // Parallax Pyramids / Mountains
    val para = (snapshot.cameraX * 0.18f) % 240f
    val silhouetteColor = biome.skyTop.copy(alpha = 0.65f)
    for (i in -1..4) {
        val baseX = (i * 220f - para) * scale
        val baseY = size.height * 0.82f
        val peakH = (90f + (i % 2) * 50f) * scale
        val w = 180f * scale
        val path = Path().apply {
            moveTo(baseX, baseY)
            lineTo(baseX + w / 2f, baseY - peakH)
            lineTo(baseX + w, baseY)
            close()
        }
        drawPath(path, color = silhouetteColor)
    }
}

private fun DrawScope.drawPixelSpikes(x: Float, y: Float, w: Float, h: Float, isPopup: Boolean) {
    val count = (w / 14f).toInt().coerceAtLeast(2)
    val toothW = w / count
    val tipColor = if (isPopup) Color(0xFFFF2A5F) else Color(0xFFE5E5E5)
    val baseColor = if (isPopup) Color(0xFF9E002B) else Color(0xFF8D99AE)
    for (i in 0 until count) {
        val sx = x + i * toothW
        drawRect(baseColor, Offset(sx + 2f, y + h * 0.45f), Size(toothW - 4f, h * 0.55f))
        drawRect(tipColor, Offset(sx + toothW * 0.25f, y), Size(toothW * 0.5f, h * 0.5f))
    }
}
