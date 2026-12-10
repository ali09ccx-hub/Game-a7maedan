package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object PixelSprites {

    private val goldBright = Color(0xFFFFC83D)
    private val goldTrim = Color(0xFFD98218)
    private val capeRed = Color(0xFFE63946)
    private val capeDark = Color(0xFF7D0E1D)
    private val cyanGlow = Color(0xFF00E5FF)

    /**
     * Studio-grade sculpted Assassin-Prince Taharqa (rendered from 144x168 baked frames
     * with real-time dynamic cape physics & glowing spear slash waves).
     */
    fun drawHero(
        scope: DrawScope,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        facingRight: Boolean,
        isGrounded: Boolean,
        isWallSliding: Boolean,
        isDashing: Boolean,
        animTime: Float,
        isMoving: Boolean,
        alpha: Float = 1f,
        spearSwingProgress: Float = 0f
    ) {
        val atlas = StudioSpriteBakery.getAtlas()
        val dir = if (facingRight) 1f else -1f
        val cx = x + w / 2f
        val cy = y + h / 2f

        // Ground shadow ellipse
        if (isGrounded && alpha > 0.65f) {
            scope.drawOval(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(cx - w * 0.65f, y + h - 5f),
                size = Size(w * 1.3f, 9f)
            )
        }

        // Dynamic real-time flowing crimson cape behind hero
        val capeFlutter = sin(animTime * (if (isMoving || !isGrounded) 15f else 4.2f)) * 6f
        val capeReach = if (isDashing) 40f else if (isMoving || !isGrounded) 27f else 15f
        val capePath = Path().apply {
            moveTo(cx - dir * 2f, y + 18f)
            quadraticTo(
                cx - dir * (capeReach * 0.65f),
                y + 24f + capeFlutter * 0.4f,
                cx - dir * (capeReach + 12f),
                y + h - 6f + capeFlutter
            )
            lineTo(cx - dir * 6f, y + h - 14f)
            close()
        }
        scope.drawPath(
            path = capePath,
            brush = Brush.linearGradient(
                colors = listOf(capeRed.copy(alpha = alpha), capeDark.copy(alpha = alpha)),
                start = Offset(cx, y + 18f),
                end = Offset(cx - dir * capeReach, y + h)
            )
        )

        // Choose baked sculpted animation frame
        val frame = when {
            spearSwingProgress > 0.05f -> {
                val idx = if (spearSwingProgress > 0.5f) 1 else 0
                atlas.heroAttack[idx]
            }
            isDashing -> atlas.heroDash
            isWallSliding -> atlas.heroWallSlide
            !isGrounded -> atlas.heroJump
            isMoving -> {
                val idx = ((animTime * 11f).toInt() % atlas.heroRun.size + atlas.heroRun.size) % atlas.heroRun.size
                atlas.heroRun[idx]
            }
            else -> {
                val idx = ((animTime * 2.2f).toInt() % atlas.heroIdle.size + atlas.heroIdle.size) % atlas.heroIdle.size
                atlas.heroIdle[idx]
            }
        }

        // Draw baked 144x168 character scaled crisply around collider
        val drawW = (w * 2.05f).roundToInt()
        val drawH = (h * 1.18f).roundToInt()
        val dstX = (cx - drawW * 0.48f).roundToInt()
        val dstY = (y + h - drawH * 0.94f).roundToInt()

        scope.scale(scaleX = if (facingRight) 1f else -1f, scaleY = 1f, pivot = Offset(cx, cy)) {
            drawImage(
                image = frame,
                dstOffset = IntOffset(dstX, dstY),
                dstSize = IntSize(drawW, drawH),
                alpha = alpha,
                filterQuality = FilterQuality.Medium
            )
        }

        // Glowing golden-cyan crescent slash wave during attack
        if (spearSwingProgress > 0.05f) {
            val arcAlpha = (spearSwingProgress * alpha).coerceIn(0f, 1f)
            scope.drawArc(
                color = goldBright.copy(alpha = arcAlpha * 0.85f),
                startAngle = if (facingRight) -55f else 125f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx + (if (facingRight) -4f else -58f), y + 4f),
                size = Size(64f, 56f),
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )
            scope.drawArc(
                color = cyanGlow.copy(alpha = arcAlpha),
                startAngle = if (facingRight) -45f else 135f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx + (if (facingRight) 2f else -62f), y + 9f),
                size = Size(60f, 46f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }
    }

    /**
     * Studio-grade sculpted Enemy Warriors & Creatures
     */
    fun drawEnemy(
        scope: DrawScope,
        e: RuntimeEnemy,
        animTime: Float
    ) {
        val atlas = StudioSpriteBakery.getAtlas()
        val frames = atlas.enemyFrames[e.type] ?: return
        val facingRight = e.dir >= 0f
        val cx = e.x + e.w / 2f
        val cy = e.y + e.h / 2f
        val speedFactor = if (e.type == EnemyType.FIRE_IMP) 11f else 7.5f
        val frameIdx = ((animTime * speedFactor + e.phase).toInt() % frames.size + frames.size) % frames.size
        val frame = frames[frameIdx]

        // Ground shadow
        if (e.type != EnemyType.FIRE_IMP) {
            scope.drawOval(
                color = Color.Black.copy(alpha = 0.38f),
                topLeft = Offset(cx - e.w * 0.62f, e.y + e.h - 5f),
                size = Size(e.w * 1.24f, 8f)
            )
        }

        val scaleMultW = when (e.type) {
            EnemyType.SCORPION -> 1.45f
            EnemyType.FIRE_IMP -> 1.45f
            EnemyType.STONE_SENTINEL -> 1.38f
            else -> 1.75f
        }
        val scaleMultH = when (e.type) {
            EnemyType.SCORPION -> 1.35f
            EnemyType.FIRE_IMP -> 1.35f
            else -> 1.18f
        }
        val drawW = (e.w * scaleMultW).roundToInt()
        val drawH = (e.h * scaleMultH).roundToInt()
        val dstX = (cx - drawW * 0.48f).roundToInt()
        val dstY = (e.y + e.h - drawH * 0.94f).roundToInt()
        val hitFilter = if (e.hitFlash > 0f) ColorFilter.tint(Color.White.copy(alpha = 0.72f), BlendMode.SrcAtop) else null

        // Windup crouch/pullback offset
        val windupShift = if (e.aiState == EnemyAiState.WINDUP) -4f * (if (facingRight) 1f else -1f) else 0f

        scope.scale(scaleX = if (facingRight) 1f else -1f, scaleY = 1f, pivot = Offset(cx, cy)) {
            drawImage(
                image = frame,
                dstOffset = IntOffset((dstX + windupShift).roundToInt(), dstY),
                dstSize = IntSize(drawW, drawH),
                colorFilter = hitFilter,
                filterQuality = FilterQuality.Medium
            )
        }

        // Crisp tactical AI indicators above enemies
        if (e.aiState == EnemyAiState.WINDUP) {
            scope.drawCircle(Color(0xFFFF2A5F).copy(alpha = 0.35f), radius = 12f, center = Offset(cx, e.y - 16f))
            scope.drawCircle(Color(0xFFFF2A5F), radius = 6.5f, center = Offset(cx, e.y - 16f))
        } else if (e.alertFlashTimer > 0f) {
            scope.drawCircle(goldBright.copy(alpha = 0.3f), radius = 10f, center = Offset(cx, e.y - 16f))
            scope.drawLine(goldBright, Offset(cx, e.y - 23f), Offset(cx, e.y - 14f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            scope.drawCircle(goldBright, radius = 2.2f, center = Offset(cx, e.y - 10f))
        }
    }

    /**
     * Towering Studio Boss Titans (196x216 baked cel-shaded models + dynamic aura halo)
     */
    fun drawBoss(
        scope: DrawScope,
        bossType: BossType,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        facingRight: Boolean,
        enraged: Boolean,
        isWindingUp: Boolean,
        hitFlash: Float,
        animTime: Float
    ) {
        val atlas = StudioSpriteBakery.getAtlas()
        val frame = atlas.bossFrames[bossType] ?: return
        val cx = x + w / 2f
        val cy = y + h / 2f
        val auraCol = if (enraged) Color(0xFFFF2A5F) else bossType.glowColor
        val pulse = sin(animTime * 8f) * 5f
        val breathe = sin(animTime * 3.5f) * 3f

        // Ground shadow
        scope.drawOval(
            color = Color.Black.copy(alpha = 0.48f),
            topLeft = Offset(cx - w * 0.65f, y + h - 8f),
            size = Size(w * 1.3f, 14f)
        )

        // Glowing Mythic Boss Halo
        if (enraged || isWindingUp) {
            scope.drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(auraCol.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.85f
                ),
                topLeft = Offset(x - 24f - pulse, y - 16f - pulse),
                size = Size(w + 48f + pulse * 2f, h + 32f + pulse * 2f)
            )
        }

        val drawW = (w * 1.48f).roundToInt()
        val drawH = (h * 1.24f).roundToInt()
        val dstX = (cx - drawW * 0.5f).roundToInt()
        val dstY = (y + h - drawH * 0.94f + breathe).roundToInt()
        val hitFilter = if (hitFlash > 0f) ColorFilter.tint(Color.White.copy(alpha = 0.78f), BlendMode.SrcAtop) else null

        scope.scale(scaleX = if (facingRight) 1f else -1f, scaleY = 1f, pivot = Offset(cx, cy)) {
            drawImage(
                image = frame,
                dstOffset = IntOffset(dstX, dstY),
                dstSize = IntSize(drawW, drawH),
                colorFilter = hitFilter,
                filterQuality = FilterQuality.Medium
            )
        }
    }

    /**
     * Friendly Commanders & Scouts standing in levels
     */
    fun drawNpc(scope: DrawScope, npc: LevelNpc, animTime: Float) {
        val atlas = StudioSpriteBakery.getAtlas()
        val sprite = atlas.npcSprites[npc.portraitId]
            ?: atlas.npcSprites[SpeakerPortraitId.COMMANDER_PIYE]
            ?: return
        val cx = npc.x
        val bob = sin(animTime * 2.5f + npc.id) * 2f

        scope.drawOval(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(cx - 22f, npc.y - 5f),
            size = Size(44f, 8f)
        )
        scope.drawImage(
            image = sprite,
            dstOffset = IntOffset((cx - 38f).roundToInt(), (npc.y - 80f + bob).roundToInt()),
            dstSize = IntSize(76, 86),
            filterQuality = FilterQuality.Medium
        )

        // Floating Golden Dialogue Signifier
        val bubbleY = npc.y - 98f + sin(animTime * 5f) * 3.5f
        scope.drawOval(
            color = Color(0xFFFDF6E3),
            topLeft = Offset(cx - 17f, bubbleY),
            size = Size(34f, 18f)
        )
        scope.drawOval(
            color = goldTrim,
            topLeft = Offset(cx - 17f, bubbleY),
            size = Size(34f, 18f),
            style = Stroke(width = 2f)
        )
        scope.drawCircle(capeRed, radius = 2.4f, center = Offset(cx - 7f, bubbleY + 9f))
        scope.drawCircle(capeRed, radius = 2.4f, center = Offset(cx, bubbleY + 9f))
        scope.drawCircle(capeRed, radius = 2.4f, center = Offset(cx + 7f, bubbleY + 9f))
    }

    /**
     * Baked Sculpted Clay Jars & Supply Crates
     */
    fun drawBreakable(scope: DrawScope, br: RuntimeBreakable) {
        if (!br.intact) return
        val atlas = StudioSpriteBakery.getAtlas()
        val x = br.base.x
        val y = br.base.y
        scope.drawOval(Color.Black.copy(alpha = 0.35f), Offset(x - 16f, y - 4f), Size(32f, 6f))
        if (br.base.type == BreakableType.CLAY_JAR) {
            scope.drawImage(
                image = atlas.clayJar,
                dstOffset = IntOffset((x - 18f).roundToInt(), (y - 38f).roundToInt()),
                dstSize = IntSize(36, 42),
                filterQuality = FilterQuality.Medium
            )
        } else {
            scope.drawImage(
                image = atlas.supplyCrate,
                dstOffset = IntOffset((x - 18f).roundToInt(), (y - 36f).roundToInt()),
                dstSize = IntSize(36, 36),
                filterQuality = FilterQuality.Medium
            )
        }
    }

    fun drawCollectible(scope: DrawScope, type: CollectibleType, x: Float, y: Float, size: Float) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        when (type) {
            CollectibleType.COIN -> {
                scope.drawCircle(goldBright.copy(alpha = 0.25f), radius = size * 0.65f, center = Offset(cx, cy))
                scope.drawCircle(goldTrim, radius = size * 0.50f, center = Offset(cx, cy))
                scope.drawCircle(goldBright, radius = size * 0.39f, center = Offset(cx, cy))
                scope.drawCircle(Color(0xFFFFF8D6), radius = size * 0.17f, center = Offset(cx - size * 0.1f, cy - size * 0.1f))
            }
            CollectibleType.GEM -> {
                scope.drawCircle(cyanGlow.copy(alpha = 0.28f), radius = size * 0.7f, center = Offset(cx, cy))
                val p = Path().apply {
                    moveTo(cx, y)
                    lineTo(x + size, cy)
                    lineTo(cx, y + size)
                    lineTo(x, cy)
                    close()
                }
                scope.drawPath(
                    p,
                    Brush.linearGradient(
                        colors = listOf(Color.White, cyanGlow, Color(0xFF0077B6)),
                        start = Offset(x, y),
                        end = Offset(x + size, y + size)
                    )
                )
            }
            CollectibleType.HEART -> {
                scope.drawCircle(capeRed.copy(alpha = 0.28f), radius = size * 0.68f, center = Offset(cx, cy))
                val p = Path().apply {
                    moveTo(cx, y + size * 0.92f)
                    cubicTo(x - size * 0.1f, y + size * 0.55f, x, y + size * 0.08f, cx, y + size * 0.32f)
                    cubicTo(x + size, y + size * 0.08f, x + size * 1.1f, y + size * 0.55f, cx, y + size * 0.92f)
                    close()
                }
                scope.drawPath(
                    p,
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFFF758F), capeRed, capeDark),
                        center = Offset(cx - size * 0.12f, y + size * 0.36f),
                        radius = size * 0.7f
                    )
                )
            }
        }
    }
}
