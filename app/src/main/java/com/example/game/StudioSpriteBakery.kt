package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.cos
import kotlin.math.sin

/**
 * Studio-grade 128x128+ sculpted sprite & tile bakery.
 * Pre-renders anatomically proportioned characters, cel-shaded armor, expressive faces,
 * carved stone masonry tiles, and weathered props into cached ImageBitmaps so gameplay runs
 * smoothly at 60 FPS with zero boxy/square geometry.
 */
object StudioSpriteBakery {

    data class BakedAtlas(
        val heroIdle: List<ImageBitmap>,
        val heroRun: List<ImageBitmap>,
        val heroJump: ImageBitmap,
        val heroWallSlide: ImageBitmap,
        val heroDash: ImageBitmap,
        val heroAttack: List<ImageBitmap>,
        val enemyFrames: Map<EnemyType, List<ImageBitmap>>,
        val bossFrames: Map<BossType, ImageBitmap>,
        val npcSprites: Map<SpeakerPortraitId, ImageBitmap>,
        val stoneTile: ImageBitmap,
        val stoneTrimTile: ImageBitmap,
        val movingTile: ImageBitmap,
        val crumblingTile: ImageBitmap,
        val drumTile: ImageBitmap,
        val clayJar: ImageBitmap,
        val supplyCrate: ImageBitmap,
        val obeliskOff: ImageBitmap,
        val obeliskOn: ImageBitmap,
        val templePortalLocked: ImageBitmap,
        val templePortalOpen: ImageBitmap,
        val mudHouse: ImageBitmap,
        val palaceArch: ImageBitmap,
        val portraits: Map<SpeakerPortraitId, ImageBitmap>
    )

    @Volatile
    private var cachedAtlas: BakedAtlas? = null

    fun getAtlas(): BakedAtlas {
        cachedAtlas?.let { return it }
        return synchronized(this) {
            cachedAtlas ?: buildAtlas().also { cachedAtlas = it }
        }
    }

    private fun buildAtlas(): BakedAtlas {
        val heroIdle = listOf(
            bakeHeroFrame(pose = HeroPose.IDLE, phase = 0f),
            bakeHeroFrame(pose = HeroPose.IDLE, phase = 1f)
        )
        val heroRun = (0 until 6).map { i ->
            bakeHeroFrame(pose = HeroPose.RUN, phase = i / 6f)
        }
        val heroJump = bakeHeroFrame(pose = HeroPose.JUMP, phase = 0f)
        val heroWall = bakeHeroFrame(pose = HeroPose.WALL_SLIDE, phase = 0f)
        val heroDash = bakeHeroFrame(pose = HeroPose.DASH, phase = 0f)
        val heroAttack = listOf(
            bakeHeroFrame(pose = HeroPose.ATTACK, phase = 0.3f),
            bakeHeroFrame(pose = HeroPose.ATTACK, phase = 0.9f)
        )

        val enemies = mapOf(
            EnemyType.SHIELD_GUARD to listOf(bakeShieldGuard(0f), bakeShieldGuard(1f), bakeShieldGuard(2f)),
            EnemyType.SHADOW_ASSASSIN to listOf(bakeShadowAssassin(0f), bakeShadowAssassin(1f), bakeShadowAssassin(2f)),
            EnemyType.SHADOW_ARCHER to listOf(bakeShadowArcher(0f), bakeShadowArcher(1f)),
            EnemyType.STONE_SENTINEL to listOf(bakeStoneSentinel(0f), bakeStoneSentinel(1f)),
            EnemyType.FIRE_IMP to listOf(bakeFireImp(0f), bakeFireImp(0.5f), bakeFireImp(1f)),
            EnemyType.SCORPION to listOf(bakeScorpion(0f), bakeScorpion(1f))
        )

        val bosses = BossType.entries.associateWith { bakeBossSprite(it) }

        val npcs = mapOf(
            SpeakerPortraitId.COMMANDER_PIYE to bakeNpcSprite(SpeakerPortraitId.COMMANDER_PIYE),
            SpeakerPortraitId.QUEEN_AMANIRENAS to bakeNpcSprite(SpeakerPortraitId.QUEEN_AMANIRENAS),
            SpeakerPortraitId.SCOUT_OSMAN to bakeNpcSprite(SpeakerPortraitId.SCOUT_OSMAN)
        )

        val portraits = SpeakerPortraitId.entries.associateWith { bakeCutscenePortrait(it) }

        return BakedAtlas(
            heroIdle = heroIdle,
            heroRun = heroRun,
            heroJump = heroJump,
            heroWallSlide = heroWall,
            heroDash = heroDash,
            heroAttack = heroAttack,
            enemyFrames = enemies,
            bossFrames = bosses,
            npcSprites = npcs,
            stoneTile = bakeStoneTile(withGoldTrim = false),
            stoneTrimTile = bakeStoneTile(withGoldTrim = true),
            movingTile = bakeMovingRuneTile(),
            crumblingTile = bakeCrumblingTile(),
            drumTile = bakeBounceDrumTile(),
            clayJar = bakeClayJar(),
            supplyCrate = bakeSupplyCrate(),
            obeliskOff = bakeObelisk(active = false),
            obeliskOn = bakeObelisk(active = true),
            templePortalLocked = bakeTemplePortal(unlocked = false),
            templePortalOpen = bakeTemplePortal(unlocked = true),
            mudHouse = bakeMudHouse(),
            palaceArch = bakePalaceArch(),
            portraits = portraits
        )
    }

    private enum class HeroPose { IDLE, RUN, JUMP, WALL_SLIDE, DASH, ATTACK }

    private fun aaPaint(color: Int = Color.WHITE): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.style = Paint.Style.FILL
    }

    private fun outlinePaint(width: Float = 2.6f, color: Int = Color.rgb(18, 9, 24)): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.STROKE
            this.strokeWidth = width
            this.strokeCap = Paint.Cap.ROUND
            this.strokeJoin = Paint.Join.ROUND
        }

    private fun newBitmap(w: Int, h: Int): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return bmp to Canvas(bmp)
    }

    // -------------------------------------------------------------------------
    // 1. HERO: Sculpted 144x168 Assassin-Prince Taharqa of Kush
    // -------------------------------------------------------------------------
    private fun bakeHeroFrame(pose: HeroPose, phase: Float): ImageBitmap {
        val w = 144
        val h = 168
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.48f
        val lean = when (pose) {
            HeroPose.DASH -> 16f
            HeroPose.RUN -> 8f
            HeroPose.ATTACK -> 11f
            HeroPose.WALL_SLIDE -> -4f
            else -> 0f
        }
        val bob = when (pose) {
            HeroPose.IDLE -> phase * 2.2f
            HeroPose.RUN -> kotlin.math.abs(sin(phase * Math.PI * 2.0)).toFloat() * -5f
            HeroPose.DASH -> 8f
            else -> 0f
        }
        val topY = 18f + bob

        val ink = outlinePaint(2.6f)
        val skinGrad = LinearGradient(cx - 14f, topY, cx + 16f, topY + 60f, Color.rgb(122, 68, 44), Color.rgb(66, 32, 22), Shader.TileMode.CLAMP)
        val whiteCloth = LinearGradient(cx - 20f, topY + 10f, cx + 22f, topY + 120f, Color.rgb(252, 247, 232), Color.rgb(206, 194, 170), Shader.TileMode.CLAMP)
        val goldMetal = LinearGradient(cx - 22f, topY + 25f, cx + 24f, topY + 95f, Color.rgb(255, 226, 112), Color.rgb(196, 118, 18), Shader.TileMode.CLAMP)
        val crimsonSash = LinearGradient(cx - 20f, topY + 65f, cx + 22f, topY + 105f, Color.rgb(235, 56, 74), Color.rgb(138, 18, 36), Shader.TileMode.CLAMP)

        // Leg kinematics (facing RIGHT)
        val strideAngle = when (pose) {
            HeroPose.RUN -> sin(phase * Math.PI * 2.0).toFloat() * 38f
            HeroPose.JUMP -> 34f
            HeroPose.DASH -> 42f
            HeroPose.ATTACK -> 22f
            HeroPose.WALL_SLIDE -> 26f
            else -> 6f
        }
        val backAngle = when (pose) {
            HeroPose.RUN -> -strideAngle
            HeroPose.JUMP -> -30f
            HeroPose.DASH -> -44f
            HeroPose.ATTACK -> -24f
            HeroPose.WALL_SLIDE -> -12f
            else -> -8f
        }

        // Back arm (holding balance)
        drawSculptedArm(c, cx - 8f + lean * 0.4f, topY + 42f, if (pose == HeroPose.RUN) -strideAngle * 0.7f else -28f, skinGrad, goldMetal, ink)

        // Back Leg & Front Leg
        drawSculptedLeg(c, cx - 4f, topY + 86f, backAngle, Color.rgb(198, 184, 158), Color.rgb(34, 22, 42), ink)
        drawSculptedLeg(c, cx + 5f, topY + 86f, strideAngle, Color.rgb(245, 238, 218), Color.rgb(44, 28, 56), ink)

        // Flowing Split Jallabiya Kilt Panels
        val kilt = Path().apply {
            moveTo(cx - 17f + lean * 0.3f, topY + 80f)
            lineTo(cx + 18f + lean * 0.3f, topY + 80f)
            quadTo(cx + 24f, topY + 106f, cx + 16f - strideAngle * 0.2f, topY + 122f)
            lineTo(cx - 22f - strideAngle * 0.25f, topY + 118f)
            quadTo(cx - 24f, topY + 100f, cx - 17f + lean * 0.3f, topY + 80f)
            close()
        }
        val pFill = aaPaint().apply { shader = whiteCloth }
        c.drawPath(kilt, pFill)
        c.drawPath(kilt, ink)

        // Sculpted Muscular Torso + Royal Tunic
        val torso = Path().apply {
            moveTo(cx - 17f + lean, topY + 34f)
            quadTo(cx + lean, topY + 29f, cx + 20f + lean, topY + 35f)
            quadTo(cx + 18f + lean * 0.5f, topY + 62f, cx + 15f + lean * 0.2f, topY + 84f)
            lineTo(cx - 15f + lean * 0.2f, topY + 84f)
            quadTo(cx - 19f + lean * 0.5f, topY + 60f, cx - 17f + lean, topY + 34f)
            close()
        }
        c.drawPath(torso, pFill)
        c.drawPath(torso, ink)

        // Ornate Golden Kushite Pectoral Collar Armor
        val chestPlate = Path().apply {
            moveTo(cx - 17f + lean, topY + 34f)
            quadTo(cx + 2f + lean, topY + 31f, cx + 20f + lean, topY + 35f)
            quadTo(cx + 14f + lean * 0.8f, topY + 56f, cx + 2f + lean * 0.8f, topY + 59f)
            quadTo(cx - 12f + lean * 0.8f, topY + 56f, cx - 17f + lean, topY + 34f)
            close()
        }
        c.drawPath(chestPlate, aaPaint().apply { shader = goldMetal })
        c.drawPath(chestPlate, ink)
        // Cyan Ankh / Sun gem on chest
        c.drawCircle(cx + 3f + lean * 0.85f, topY + 46f, 4.5f, aaPaint(Color.rgb(0, 229, 255)))
        c.drawCircle(cx + 3f + lean * 0.85f, topY + 46f, 4.5f, outlinePaint(1.5f))

        // Crimson Assassin Waist Sash & Trailing Ribbon
        val sash = Path().apply {
            moveTo(cx - 16f + lean * 0.2f, topY + 71f)
            lineTo(cx + 16f + lean * 0.2f, topY + 70f)
            lineTo(cx + 17f + lean * 0.2f, topY + 83f)
            lineTo(cx - 17f + lean * 0.2f, topY + 84f)
            close()
        }
        c.drawPath(sash, aaPaint().apply { shader = crimsonSash })
        c.drawPath(sash, ink)

        // Neck + Sculpted Nubian Hero Head, Nose, Jawline, Facial Detail & Glowing Eyes
        val hx = cx + 2f + lean
        val hy = topY + 14f
        c.drawRoundRect(RectF(hx - 6f, hy + 12f, hx + 6f, hy + 24f), 3f, 3f, aaPaint().apply { shader = skinGrad })

        // Sculpted Head Profile (chin, jawline, cheekbone)
        val face = Path().apply {
            moveTo(hx - 12f, hy - 8f)
            quadTo(hx + 4f, hy - 14f, hx + 13f, hy - 4f)
            lineTo(hx + 15f, hy + 2f) // brow
            lineTo(hx + 17f, hy + 7f) // strong nose bridge
            lineTo(hx + 14f, hy + 9f)
            lineTo(hx + 13f, hy + 15f) // strong jawline
            quadTo(hx + 2f, hy + 20f, hx - 10f, hy + 13f)
            close()
        }
        c.drawPath(face, aaPaint().apply { shader = skinGrad })
        c.drawPath(face, ink)

        // Dark beard/mustache trim & expressive eye
        c.drawPath(
            Path().apply {
                moveTo(hx + 2f, hy + 14f)
                lineTo(hx + 13f, hy + 14f)
                quadTo(hx + 8f, hy + 18f, hx - 1f, hy + 16f)
                close()
            },
            aaPaint(Color.rgb(22, 12, 14))
        )
        // Intense white-cyan glowing eye + dark brow
        c.drawLine(hx + 3f, hy + 1f, hx + 13f, hy + 3f, outlinePaint(2.8f, Color.rgb(18, 9, 12)))
        c.drawOval(RectF(hx + 4.5f, hy + 3.5f, hx + 12f, hy + 7.5f), aaPaint(Color.rgb(0, 238, 255)))
        c.drawCircle(hx + 9f, hy + 5.5f, 1.4f, aaPaint(Color.WHITE))

        // Sculpted White Assassin Hood / Kushite Royal Emama with Draped Tail
        val hood = Path().apply {
            moveTo(hx - 17f, hy + 11f)
            quadTo(hx - 20f, hy - 14f, hx + 1f, hy - 18f)
            quadTo(hx + 16f, hy - 16f, hx + 18f, hy - 2f)
            lineTo(hx + 9f, hy + 1f) // peak shadow over brow!
            quadTo(hx - 3f, hy - 2f, hx - 10f, hy + 12f)
            close()
        }
        c.drawPath(hood, aaPaint().apply { shader = whiteCloth })
        c.drawPath(hood, ink)

        // Golden Diadem + Uraeus Crown Emblem
        val crownBand = Path().apply {
            moveTo(hx - 14f, hy - 6f)
            quadTo(hx + 3f, hy - 10f, hx + 16f, hy - 4f)
            lineTo(hx + 16f, hy + 0.5f)
            quadTo(hx + 3f, hy - 5f, hx - 14f, hy - 1f)
            close()
        }
        c.drawPath(crownBand, aaPaint().apply { shader = goldMetal })
        c.drawPath(crownBand, ink)
        c.drawCircle(hx + 14.5f, hy - 4f, 3.6f, aaPaint(Color.rgb(0, 229, 255)))

        // Front Arm + Long Golden Kushite Spear
        val thrustOffset = when (pose) {
            HeroPose.ATTACK -> if (phase > 0.5f) 24f else 12f
            HeroPose.DASH -> 10f
            else -> 0f
        }
        val shoulderX = cx + 6f + lean
        val shoulderY = topY + 42f
        val armAngle = when (pose) {
            HeroPose.ATTACK -> -6f
            HeroPose.WALL_SLIDE -> -42f
            HeroPose.RUN -> strideAngle * 0.55f - 10f
            else -> 18f
        }
        val handPos = drawSculptedArm(c, shoulderX, shoulderY, armAngle, skinGrad, goldMetal, ink)

        // Long Ornate Spear in Hand
        val spearTilt = when (pose) {
            HeroPose.ATTACK -> -0.05f
            HeroPose.WALL_SLIDE -> -0.65f
            HeroPose.JUMP -> -0.25f
            else -> -0.14f
        }
        val cosT = cos(spearTilt.toDouble()).toFloat()
        val sinT = sin(spearTilt.toDouble()).toFloat()
        val backDist = 28f - thrustOffset * 0.4f
        val tipDist = 50f + thrustOffset
        val sx1 = handPos.first - cosT * backDist
        val sy1 = handPos.second - sinT * backDist
        val sx2 = handPos.first + cosT * tipDist
        val sy2 = handPos.second + sinT * tipDist

        c.drawLine(sx1, sy1, sx2, sy2, outlinePaint(6.5f, Color.rgb(36, 18, 10)))
        c.drawLine(sx1, sy1, sx2, sy2, outlinePaint(4.0f, Color.rgb(218, 152, 42)))

        // Leaf-shaped glowing Kushite Spearhead
        val nx = -sinT
        val ny = cosT
        val blade = Path().apply {
            moveTo(sx2 + cosT * 18f, sy2 + sinT * 18f)
            quadTo(sx2 + nx * 7.5f, sy2 + ny * 7.5f, sx2 - cosT * 8f, sy2 - sinT * 8f)
            quadTo(sx2 - nx * 7.5f, sy2 - ny * 7.5f, sx2 + cosT * 18f, sy2 + sinT * 18f)
            close()
        }
        val bladeGrad = LinearGradient(sx2 - cosT * 8f, sy2 - sinT * 8f, sx2 + cosT * 18f, sy2 + sinT * 18f, Color.rgb(0, 229, 255), Color.WHITE, Shader.TileMode.CLAMP)
        c.drawPath(blade, aaPaint().apply { shader = bladeGrad })
        c.drawPath(blade, outlinePaint(1.8f, Color.rgb(12, 34, 48)))

        return bmp.asImageBitmap()
    }

    private fun drawSculptedLeg(
        c: Canvas,
        hipX: Float,
        hipY: Float,
        angleDeg: Float,
        thighCol: Int,
        bootCol: Int,
        ink: Paint
    ) {
        c.save()
        c.rotate(-angleDeg, hipX, hipY)
        // Thigh
        val thigh = Path().apply {
            moveTo(hipX - 7f, hipY)
            quadTo(hipX + 9f, hipY + 2f, hipX + 7f, hipY + 26f)
            lineTo(hipX - 6f, hipY + 26f)
            close()
        }
        c.drawPath(thigh, aaPaint(thighCol))
        c.drawPath(thigh, ink)
        // Armored Shin & Greave Boot
        val boot = Path().apply {
            moveTo(hipX - 6.5f, hipY + 24f)
            lineTo(hipX + 7f, hipY + 24f)
            lineTo(hipX + 6f, hipY + 46f)
            lineTo(hipX + 12f, hipY + 51f)
            lineTo(hipX - 6f, hipY + 51f)
            close()
        }
        c.drawPath(boot, aaPaint(bootCol))
        c.drawPath(boot, ink)
        // Gold knee guard
        c.drawRoundRect(RectF(hipX - 6f, hipY + 21f, hipX + 7f, hipY + 27f), 3f, 3f, aaPaint(Color.rgb(255, 200, 61)))
        c.drawRoundRect(RectF(hipX - 6f, hipY + 21f, hipX + 7f, hipY + 27f), 3f, 3f, outlinePaint(1.6f))
        c.restore()
    }

    private fun drawSculptedArm(
        c: Canvas,
        shX: Float,
        shY: Float,
        angleDeg: Float,
        skinShader: Shader,
        goldShader: Shader,
        ink: Paint
    ): Pair<Float, Float> {
        val rad = Math.toRadians(angleDeg.toDouble())
        val elbowX = shX + (cos(rad) * 18.0).toFloat()
        val elbowY = shY + (sin(rad) * 18.0).toFloat()
        val handX = elbowX + (cos(rad - 0.35) * 16.0).toFloat()
        val handY = elbowY + (sin(rad - 0.35) * 16.0).toFloat()

        // Pauldron cap
        c.drawCircle(shX, shY, 8f, aaPaint().apply { shader = goldShader })
        c.drawCircle(shX, shY, 8f, ink)
        // Upper arm + Forearm with gold bracer
        c.drawLine(shX, shY, elbowX, elbowY, outlinePaint(10f, Color.rgb(18, 9, 24)))
        c.drawLine(shX, shY, elbowX, elbowY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = skinShader; strokeWidth = 6.5f; strokeCap = Paint.Cap.ROUND
        })
        c.drawLine(elbowX, elbowY, handX, handY, outlinePaint(9.5f, Color.rgb(18, 9, 24)))
        c.drawLine(elbowX, elbowY, handX, handY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = goldShader; strokeWidth = 6.2f; strokeCap = Paint.Cap.ROUND
        })
        c.drawCircle(handX, handY, 4.5f, aaPaint().apply { shader = skinShader })
        c.drawCircle(handX, handY, 4.5f, outlinePaint(1.5f))
        return handX to handY
    }

    // -------------------------------------------------------------------------
    // 2. ENEMIES (6 Distinct Sculpted Foes at 128x144 - 160x170)
    // -------------------------------------------------------------------------
    private fun bakeShieldGuard(frameIdx: Float): ImageBitmap {
        val w = 136
        val h = 152
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.48f
        val stride = when (frameIdx.toInt()) { 0 -> 18f; 1 -> 0f; else -> -18f }
        val ink = outlinePaint(2.6f)
        val bronze = LinearGradient(cx - 24f, 20f, cx + 24f, 120f, Color.rgb(225, 165, 86), Color.rgb(112, 58, 28), Shader.TileMode.CLAMP)
        val armor = LinearGradient(cx - 20f, 40f, cx + 20f, 110f, Color.rgb(112, 52, 42), Color.rgb(52, 22, 20), Shader.TileMode.CLAMP)

        drawSculptedLeg(c, cx - 7f, 94f, -stride, Color.rgb(66, 36, 30), Color.rgb(34, 18, 22), ink)
        drawSculptedLeg(c, cx + 7f, 94f, stride, Color.rgb(86, 46, 38), Color.rgb(42, 22, 28), ink)

        // Heavy Armored Torso
        val torso = Path().apply {
            moveTo(cx - 21f, 44f); quadTo(cx, 38f, cx + 22f, 44f)
            lineTo(cx + 18f, 96f); lineTo(cx - 18f, 96f); close()
        }
        c.drawPath(torso, aaPaint().apply { shader = armor }); c.drawPath(torso, ink)
        c.drawRoundRect(RectF(cx - 20f, 48f, cx + 20f, 66f), 6f, 6f, aaPaint().apply { shader = bronze })

        // Bronze Helmet + Sweeping Crimson Plume
        val plume = Path().apply {
            moveTo(cx - 6f, 20f)
            quadTo(cx - 26f, 4f, cx - 28f, 34f)
            quadTo(cx - 16f, 26f, cx - 6f, 32f); close()
        }
        c.drawPath(plume, aaPaint(Color.rgb(226, 48, 66))); c.drawPath(plume, ink)
        val helm = Path().apply {
            moveTo(cx - 15f, 44f); quadTo(cx - 17f, 16f, cx + 2f, 16f)
            quadTo(cx + 18f, 18f, cx + 18f, 42f); lineTo(cx + 6f, 44f); close()
        }
        c.drawPath(helm, aaPaint().apply { shader = bronze }); c.drawPath(helm, ink)
        // Menacing red visor eye
        c.drawOval(RectF(cx + 5f, 28f, cx + 15f, 34f), aaPaint(Color.rgb(255, 58, 92)))

        // Thrusting Spear behind shield
        c.drawLine(cx - 4f, 68f, cx + 56f, 62f, outlinePaint(5.5f, Color.rgb(34, 16, 12)))
        c.drawLine(cx - 4f, 68f, cx + 56f, 62f, outlinePaint(3.5f, Color.rgb(255, 204, 72)))
        val tip = Path().apply { moveTo(cx + 64f, 61f); lineTo(cx + 48f, 55f); lineTo(cx + 48f, 67f); close() }
        c.drawPath(tip, aaPaint(Color.rgb(240, 244, 250))); c.drawPath(tip, outlinePaint(1.6f))

        // Towering Ornate Curved Kushite Tower Shield
        val shield = Path().apply {
            moveTo(cx + 10f, 36f)
            quadTo(cx + 30f, 34f, cx + 32f, 52f)
            lineTo(cx + 30f, 114f)
            quadTo(cx + 20f, 124f, cx + 8f, 116f)
            close()
        }
        c.drawPath(shield, aaPaint().apply { shader = bronze }); c.drawPath(shield, ink)
        c.drawOval(RectF(cx + 14f, 62f, cx + 27f, 88f), aaPaint(Color.rgb(214, 40, 58)))
        c.drawOval(RectF(cx + 14f, 62f, cx + 27f, 88f), outlinePaint(1.8f, Color.rgb(255, 224, 102)))
        return bmp.asImageBitmap()
    }

    private fun bakeShadowAssassin(frameIdx: Float): ImageBitmap {
        val w = 132
        val h = 148
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.48f
        val stride = when (frameIdx.toInt()) { 0 -> 28f; 1 -> 6f; else -> -28f }
        val ink = outlinePaint(2.4f, Color.rgb(10, 4, 18))
        val shadowCloth = LinearGradient(cx - 22f, 18f, cx + 22f, 130f, Color.rgb(54, 24, 82), Color.rgb(20, 8, 34), Shader.TileMode.CLAMP)

        // Whipping Crimson Scarf Tail
        val scarf = Path().apply {
            moveTo(cx - 4f, 36f)
            quadTo(cx - 32f, 24f + frameIdx * 4f, cx - 50f, 44f - frameIdx * 4f)
            quadTo(cx - 30f, 48f, cx - 2f, 46f); close()
        }
        c.drawPath(scarf, aaPaint(Color.rgb(255, 42, 95))); c.drawPath(scarf, ink)

        drawSculptedLeg(c, cx - 5f, 88f, -stride, Color.rgb(34, 15, 56), Color.rgb(16, 8, 28), ink)
        drawSculptedLeg(c, cx + 6f, 88f, stride, Color.rgb(48, 22, 76), Color.rgb(20, 10, 34), ink)

        // Agile Crouched Tunic
        val body = Path().apply {
            moveTo(cx - 13f, 38f); quadTo(cx + 8f, 35f, cx + 19f, 42f)
            lineTo(cx + 15f, 92f); lineTo(cx - 14f, 92f); close()
        }
        c.drawPath(body, aaPaint().apply { shader = shadowCloth }); c.drawPath(body, ink)
        c.drawRect(RectF(cx - 14f, 72f, cx + 16f, 81f), aaPaint(Color.rgb(255, 42, 95)))

        // Sharp Beaked Shadow Hood & Mask
        val hood = Path().apply {
            moveTo(cx - 14f, 42f); quadTo(cx - 14f, 12f, cx + 6f, 12f)
            lineTo(cx + 22f, 28f); lineTo(cx + 14f, 42f); close()
        }
        c.drawPath(hood, aaPaint().apply { shader = shadowCloth }); c.drawPath(hood, ink)
        c.drawOval(RectF(cx + 4f, 24f, cx + 14f, 30f), aaPaint(Color.rgb(255, 56, 104)))

        // Curved Obsidian-Violet Dagger
        val dagger = Path().apply {
            moveTo(cx + 12f, 64f)
            quadTo(cx + 36f, 68f, cx + 52f, 48f)
            quadTo(cx + 34f, 56f, cx + 12f, 58f); close()
        }
        c.drawPath(dagger, aaPaint(Color.rgb(224, 170, 255))); c.drawPath(dagger, ink)
        return bmp.asImageBitmap()
    }

    private fun bakeShadowArcher(frameIdx: Float): ImageBitmap {
        val w = 132
        val h = 148
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.46f
        val stride = if (frameIdx > 0.5f) 18f else -10f
        val ink = outlinePaint(2.4f)
        val indigo = LinearGradient(cx - 20f, 14f, cx + 20f, 120f, Color.rgb(78, 32, 168), Color.rgb(34, 12, 76), Shader.TileMode.CLAMP)

        // Arrow Quiver on back
        c.save(); c.rotate(-16f, cx - 12f, 52f)
        c.drawRoundRect(RectF(cx - 22f, 32f, cx - 8f, 72f), 4f, 4f, aaPaint(Color.rgb(142, 84, 48)))
        c.drawRoundRect(RectF(cx - 22f, 32f, cx - 8f, 72f), 4f, 4f, ink)
        c.drawCircle(cx - 18f, 28f, 3f, aaPaint(Color.rgb(255, 190, 56)))
        c.drawCircle(cx - 12f, 27f, 3f, aaPaint(Color.rgb(255, 190, 56)))
        c.restore()

        drawSculptedLeg(c, cx - 5f, 88f, -stride, Color.rgb(42, 18, 92), Color.rgb(20, 10, 40), ink)
        drawSculptedLeg(c, cx + 6f, 88f, stride, Color.rgb(58, 26, 118), Color.rgb(24, 12, 46), ink)

        val robe = Path().apply {
            moveTo(cx - 14f, 38f); lineTo(cx + 16f, 38f)
            lineTo(cx + 18f, 94f); lineTo(cx - 16f, 94f); close()
        }
        c.drawPath(robe, aaPaint().apply { shader = indigo }); c.drawPath(robe, ink)

        // Hooded Archer Head + Glowing Amber Eye
        val hood = Path().apply {
            moveTo(cx - 13f, 40f); quadTo(cx - 12f, 12f, cx + 4f, 13f)
            quadTo(cx + 17f, 16f, cx + 16f, 40f); close()
        }
        c.drawPath(hood, aaPaint().apply { shader = indigo }); c.drawPath(hood, ink)
        c.drawOval(RectF(cx + 5f, 24f, cx + 13f, 30f), aaPaint(Color.rgb(255, 168, 36)))

        // Curved Golden Horn Bow + Nocked Energy Arrow
        val bow = Path().apply {
            moveTo(cx + 22f, 26f)
            quadTo(cx + 46f, 60f, cx + 22f, 94f)
        }
        c.drawPath(bow, outlinePaint(6f, Color.rgb(28, 14, 10)))
        c.drawPath(bow, outlinePaint(3.5f, Color.rgb(255, 204, 68)))
        c.drawLine(cx + 22f, 26f, cx + 22f, 94f, outlinePaint(1.5f, Color.rgb(220, 235, 255)))
        c.drawLine(cx + 8f, 60f, cx + 44f, 60f, outlinePaint(2.8f, Color.rgb(255, 159, 28)))
        return bmp.asImageBitmap()
    }

    private fun bakeStoneSentinel(frameIdx: Float): ImageBitmap {
        val w = 164
        val h = 176
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.5f
        val stomp = if (frameIdx > 0.5f) -5f else 0f
        val ink = outlinePaint(3.0f, Color.rgb(18, 22, 28))
        val granite = LinearGradient(cx - 42f, 12f, cx + 42f, 156f, Color.rgb(138, 148, 158), Color.rgb(58, 66, 74), Shader.TileMode.CLAMP)
        val gold = LinearGradient(cx - 45f, 32f, cx + 45f, 64f, Color.rgb(255, 220, 95), Color.rgb(176, 106, 18), Shader.TileMode.CLAMP)

        // Pillar legs
        c.drawRoundRect(RectF(cx - 32f, 106f, cx - 8f, 166f), 6f, 6f, aaPaint().apply { shader = granite })
        c.drawRoundRect(RectF(cx - 32f, 106f, cx - 8f, 166f), 6f, 6f, ink)
        c.drawRoundRect(RectF(cx + 8f, 106f + stomp, cx + 32f, 166f + stomp), 6f, 6f, aaPaint().apply { shader = granite })
        c.drawRoundRect(RectF(cx + 8f, 106f + stomp, cx + 32f, 166f + stomp), 6f, 6f, ink)

        // Towering Chiseled Granite Torso
        val torso = Path().apply {
            moveTo(cx - 42f, 44f); quadTo(cx, 34f, cx + 42f, 44f)
            lineTo(cx + 34f, 114f); lineTo(cx - 34f, 114f); close()
        }
        c.drawPath(torso, aaPaint().apply { shader = granite }); c.drawPath(torso, ink)
        // Cracks & carved gold temple collar
        c.drawLine(cx - 22f, 58f, cx - 12f, 82f, outlinePaint(2.2f, Color.rgb(32, 36, 42)))
        c.drawLine(cx + 24f, 70f, cx + 14f, 96f, outlinePaint(2.2f, Color.rgb(32, 36, 42)))
        c.drawRoundRect(RectF(cx - 44f, 40f, cx + 44f, 56f), 6f, 6f, aaPaint().apply { shader = gold })
        c.drawRoundRect(RectF(cx - 44f, 40f, cx + 44f, 56f), 6f, 6f, ink)

        // Glowing Cyan Crystal Core
        val coreGlow = RadialGradient(cx, 80f, 20f, Color.rgb(0, 240, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(cx, 80f, 20f, aaPaint().apply { shader = coreGlow })
        c.drawCircle(cx, 80f, 11f, aaPaint(Color.rgb(0, 229, 255)))
        c.drawCircle(cx, 80f, 11f, ink)

        // Crowned Pharaoh-Stone Head
        val head = Path().apply {
            moveTo(cx - 20f, 42f); lineTo(cx - 24f, 14f); lineTo(cx + 24f, 14f); lineTo(cx + 20f, 42f); close()
        }
        c.drawPath(head, aaPaint().apply { shader = granite }); c.drawPath(head, ink)
        c.drawRoundRect(RectF(cx - 26f, 8f, cx + 26f, 20f), 4f, 4f, aaPaint().apply { shader = gold })
        c.drawOval(RectF(cx - 12f, 24f, cx - 3f, 31f), aaPaint(Color.rgb(0, 229, 255)))
        c.drawOval(RectF(cx + 3f, 24f, cx + 12f, 31f), aaPaint(Color.rgb(0, 229, 255)))

        // Massive Chiseled Gauntlet Fist
        c.drawRoundRect(RectF(cx + 30f, 66f + stomp * 2f, cx + 56f, 108f + stomp * 2f), 8f, 8f, aaPaint().apply { shader = granite })
        c.drawRoundRect(RectF(cx + 30f, 66f + stomp * 2f, cx + 56f, 108f + stomp * 2f), 8f, 8f, ink)
        return bmp.asImageBitmap()
    }

    private fun bakeFireImp(flapPhase: Float): ImageBitmap {
        val w = 136
        val h = 124
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.5f
        val cy = h * 0.54f
        val flapY = (flapPhase - 0.5f) * 34f
        val ink = outlinePaint(2.4f, Color.rgb(36, 8, 8))
        val wingGrad = LinearGradient(cx - 50f, cy - 36f, cx + 50f, cy + 20f, Color.rgb(255, 206, 68), Color.rgb(218, 42, 48), Shader.TileMode.CLAMP)

        // Layered Demon/Falcon Wings
        val leftW = Path().apply {
            moveTo(cx - 6f, cy); quadTo(cx - 34f, cy - 42f + flapY, cx - 58f, cy - 18f + flapY)
            quadTo(cx - 42f, cy + 12f, cx - 10f, cy + 12f); close()
        }
        val rightW = Path().apply {
            moveTo(cx + 6f, cy); quadTo(cx + 34f, cy - 42f + flapY, cx + 58f, cy - 18f + flapY)
            quadTo(cx + 42f, cy + 12f, cx + 10f, cy + 12f); close()
        }
        c.drawPath(leftW, aaPaint().apply { shader = wingGrad }); c.drawPath(leftW, ink)
        c.drawPath(rightW, aaPaint().apply { shader = wingGrad }); c.drawPath(rightW, ink)

        // Horned Molten Body + Fierce Eyes
        val body = Path().apply {
            moveTo(cx - 18f, cy - 16f); quadTo(cx, cy - 28f, cx + 18f, cy - 16f)
            quadTo(cx + 22f, cy + 18f, cx, cy + 32f); quadTo(cx - 22f, cy + 18f, cx - 18f, cy - 16f); close()
        }
        c.drawPath(body, aaPaint(Color.rgb(196, 32, 44))); c.drawPath(body, ink)
        c.drawOval(RectF(cx + 3f, cy - 8f, cx + 14f, cy - 1f), aaPaint(Color.rgb(255, 232, 92)))
        c.drawOval(RectF(cx - 12f, cy - 8f, cx - 2f, cy - 1f), aaPaint(Color.rgb(255, 232, 92)))
        return bmp.asImageBitmap()
    }

    private fun bakeScorpion(frameIdx: Float): ImageBitmap {
        val w = 148
        val h = 112
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.5f
        val legShift = if (frameIdx > 0.5f) 6f else -6f
        val ink = outlinePaint(2.4f, Color.rgb(22, 6, 36))
        val shell = LinearGradient(cx - 34f, 44f, cx + 36f, 92f, Color.rgb(162, 66, 236), Color.rgb(66, 18, 108), Shader.TileMode.CLAMP)

        // Articulated Legs
        for (i in 0..3) {
            val lx = cx - 26f + i * 16f
            val dir = if (i % 2 == 0) legShift else -legShift
            c.drawLine(lx, 74f, lx + dir, 100f, outlinePaint(5f, Color.rgb(24, 8, 42)))
            c.drawLine(lx, 74f, lx + dir, 100f, outlinePaint(2.5f, Color.rgb(132, 54, 198)))
        }
        // Segmented Curved Stinger Tail
        val tail = Path().apply {
            moveTo(cx - 24f, 70f)
            quadTo(cx - 56f, 44f, cx - 26f, 16f)
            quadTo(cx - 8f, 10f, cx - 4f, 22f)
        }
        c.drawPath(tail, outlinePaint(12f, Color.rgb(22, 6, 36)))
        c.drawPath(tail, outlinePaint(8f, Color.rgb(122, 36, 192)))
        c.drawCircle(cx - 2f, 24f, 8f, aaPaint(Color.rgb(255, 42, 95)))
        c.drawCircle(cx - 2f, 24f, 8f, ink)

        // Armored Carapace Body
        c.drawOval(RectF(cx - 32f, 52f, cx + 34f, 86f), aaPaint().apply { shader = shell })
        c.drawOval(RectF(cx - 32f, 52f, cx + 34f, 86f), ink)
        // Golden Pincer Claw
        val claw = Path().apply {
            moveTo(cx + 30f, 66f); quadTo(cx + 56f, 46f, cx + 66f, 62f)
            lineTo(cx + 48f, 68f); lineTo(cx + 64f, 78f); quadTo(cx + 48f, 88f, cx + 30f, 72f); close()
        }
        c.drawPath(claw, aaPaint(Color.rgb(255, 200, 61))); c.drawPath(claw, ink)
        c.drawCircle(cx + 22f, 63f, 3.5f, aaPaint(Color.rgb(255, 42, 95)))
        return bmp.asImageBitmap()
    }

    // -------------------------------------------------------------------------
    // 3. BOSSES: 196x216 Towering Warlords & Mythic Titans
    // -------------------------------------------------------------------------
    private fun bakeBossSprite(bossType: BossType): ImageBitmap {
        val w = 196
        val h = 216
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.5f
        val ink = outlinePaint(3.2f, Color.rgb(16, 6, 24))
        val colA = android.graphics.Color.argb(
            255,
            (bossType.primaryColor.red * 255).toInt(),
            (bossType.primaryColor.green * 255).toInt(),
            (bossType.primaryColor.blue * 255).toInt()
        )
        val glowA = android.graphics.Color.argb(
            255,
            (bossType.glowColor.red * 255).toInt(),
            (bossType.glowColor.green * 255).toInt(),
            (bossType.glowColor.blue * 255).toInt()
        )
        val goldGrad = LinearGradient(cx - 48f, 20f, cx + 48f, 160f, Color.rgb(255, 224, 102), Color.rgb(172, 96, 16), Shader.TileMode.CLAMP)
        val armorGrad = LinearGradient(cx - 48f, 40f, cx + 48f, 170f, colA, Color.rgb(24, 12, 34), Shader.TileMode.CLAMP)

        // Regal Mantle Cloak
        val mantle = Path().apply {
            moveTo(cx - 34f, 54f); lineTo(cx + 34f, 54f)
            quadTo(cx + 68f, 130f, cx + 56f, 198f)
            lineTo(cx - 64f, 198f); quadTo(cx - 68f, 130f, cx - 34f, 54f); close()
        }
        c.drawPath(mantle, aaPaint(Color.rgb(26, 10, 38))); c.drawPath(mantle, ink)

        // Armored Pillar Legs
        drawSculptedLeg(c, cx - 20f, 136f, -8f, Color.rgb(42, 24, 58), Color.rgb(18, 10, 28), ink)
        drawSculptedLeg(c, cx + 20f, 136f, 8f, Color.rgb(54, 30, 72), Color.rgb(22, 12, 34), ink)

        // Towering Sculpted Chest Plate + Spiked Pauldrons
        val chest = Path().apply {
            moveTo(cx - 46f, 56f); quadTo(cx, 44f, cx + 46f, 56f)
            lineTo(cx + 36f, 140f); lineTo(cx - 36f, 140f); close()
        }
        c.drawPath(chest, aaPaint().apply { shader = armorGrad }); c.drawPath(chest, ink)

        // Gold Collar & Glowing Boss Heart Core
        val pauldrons = Path().apply {
            moveTo(cx - 60f, 52f); quadTo(cx, 42f, cx + 60f, 52f)
            lineTo(cx + 46f, 76f); lineTo(cx - 46f, 76f); close()
        }
        c.drawPath(pauldrons, aaPaint().apply { shader = goldGrad }); c.drawPath(pauldrons, ink)
        c.drawCircle(cx, 98f, 20f, aaPaint().apply {
            shader = RadialGradient(cx, 98f, 20f, glowA, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        })
        c.drawCircle(cx, 98f, 11f, aaPaint(glowA)); c.drawCircle(cx, 98f, 11f, ink)

        // Horned Royal Helm / Mythic Visage
        val helm = Path().apply {
            moveTo(cx - 24f, 52f); quadTo(cx - 26f, 18f, cx, 14f)
            quadTo(cx + 26f, 18f, cx + 24f, 52f); close()
        }
        c.drawPath(helm, aaPaint().apply { shader = armorGrad }); c.drawPath(helm, ink)

        // Sweeping Curved Horns
        val leftHorn = Path().apply { moveTo(cx - 20f, 28f); quadTo(cx - 48f, 14f, cx - 44f, 2f); quadTo(cx - 30f, 18f, cx - 14f, 22f); close() }
        val rightHorn = Path().apply { moveTo(cx + 20f, 28f); quadTo(cx + 48f, 14f, cx + 44f, 2f); quadTo(cx + 30f, 18f, cx + 14f, 22f); close() }
        c.drawPath(leftHorn, aaPaint().apply { shader = goldGrad }); c.drawPath(leftHorn, ink)
        c.drawPath(rightHorn, aaPaint().apply { shader = goldGrad }); c.drawPath(rightHorn, ink)

        // Glowing Eyes
        c.drawOval(RectF(cx - 14f, 28f, cx - 3f, 36f), aaPaint(glowA))
        c.drawOval(RectF(cx + 3f, 28f, cx + 14f, 36f), aaPaint(glowA))

        // Massive Royal Crescent Halberd / Eclipse Blade
        c.drawLine(cx + 28f, 134f, cx + 68f, 32f, outlinePaint(8f, Color.rgb(34, 16, 12)))
        c.drawLine(cx + 28f, 134f, cx + 68f, 32f, outlinePaint(5f, Color.rgb(255, 204, 68)))
        val axeHead = Path().apply {
            moveTo(cx + 64f, 24f); quadTo(cx + 92f, 44f, cx + 62f, 74f)
            quadTo(cx + 74f, 48f, cx + 54f, 38f); close()
        }
        c.drawPath(axeHead, aaPaint(glowA)); c.drawPath(axeHead, ink)
        return bmp.asImageBitmap()
    }

    // -------------------------------------------------------------------------
    // 4. FRIENDLY COMMANDERS & SCOUTS (World Sprites + 240x240 Cutscene Portraits)
    // -------------------------------------------------------------------------
    private fun bakeNpcSprite(id: SpeakerPortraitId): ImageBitmap {
        val w = 136
        val h = 154
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.46f
        val ink = outlinePaint(2.4f)
        val robeColor = when (id) {
            SpeakerPortraitId.QUEEN_AMANIRENAS -> Color.rgb(168, 24, 84)
            SpeakerPortraitId.COMMANDER_PIYE -> Color.rgb(34, 68, 124)
            else -> Color.rgb(44, 108, 78)
        }
        val goldGrad = LinearGradient(cx - 24f, 14f, cx + 24f, 110f, Color.rgb(255, 224, 102), Color.rgb(184, 112, 22), Shader.TileMode.CLAMP)
        val skinGrad = LinearGradient(cx - 12f, 14f, cx + 14f, 48f, Color.rgb(122, 68, 44), Color.rgb(66, 32, 22), Shader.TileMode.CLAMP)

        // Banner Staff
        c.drawLine(cx + 26f, 148f, cx + 26f, 12f, outlinePaint(5f, Color.rgb(212, 163, 115)))
        val flag = Path().apply {
            moveTo(cx + 28f, 16f); lineTo(cx + 62f, 26f); lineTo(cx + 56f, 54f); lineTo(cx + 28f, 48f); close()
        }
        c.drawPath(flag, aaPaint(Color.rgb(220, 46, 62))); c.drawPath(flag, ink)

        // Royal Draped Robe
        val robe = Path().apply {
            moveTo(cx - 18f, 44f); quadTo(cx, 38f, cx + 18f, 44f)
            lineTo(cx + 22f, 146f); lineTo(cx - 22f, 146f); close()
        }
        c.drawPath(robe, aaPaint(robeColor)); c.drawPath(robe, ink)
        c.drawRoundRect(RectF(cx - 19f, 44f, cx + 19f, 60f), 5f, 5f, aaPaint().apply { shader = goldGrad })

        // Expressive Nubian Face + Crown / Turban
        c.drawRoundRect(RectF(cx - 12f, 18f, cx + 13f, 44f), 8f, 8f, aaPaint().apply { shader = skinGrad })
        c.drawRoundRect(RectF(cx - 12f, 18f, cx + 13f, 44f), 8f, 8f, ink)
        c.drawOval(RectF(cx + 2f, 27f, cx + 9f, 32f), aaPaint(Color.WHITE))
        c.drawCircle(cx + 6f, 29.5f, 1.5f, aaPaint(Color.rgb(26, 16, 12)))

        if (id == SpeakerPortraitId.SCOUT_OSMAN) {
            c.drawOval(RectF(cx - 16f, 8f, cx + 16f, 26f), aaPaint(Color.rgb(245, 238, 218)))
            c.drawOval(RectF(cx - 16f, 8f, cx + 16f, 26f), ink)
        } else {
            c.drawRoundRect(RectF(cx - 14f, 10f, cx + 14f, 23f), 4f, 4f, aaPaint().apply { shader = goldGrad })
            c.drawRoundRect(RectF(cx - 14f, 10f, cx + 14f, 23f), 4f, 4f, ink)
        }
        return bmp.asImageBitmap()
    }

    private fun bakeCutscenePortrait(id: SpeakerPortraitId): ImageBitmap {
        val size = 240
        val (bmp, c) = newBitmap(size, size)
        val cx = size * 0.5f
        val isBoss = id.name.startsWith("BOSS_")
        val ink = outlinePaint(3.4f, Color.rgb(18, 8, 26))

        val bg = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            if (isBoss) Color.rgb(68, 14, 48) else Color.rgb(26, 22, 64),
            if (isBoss) Color.rgb(18, 4, 16) else Color.rgb(12, 34, 48),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), aaPaint().apply { shader = bg })

        // Atmospheric Halo Behind Head
        val glowCol = when (id) {
            SpeakerPortraitId.QUEEN_AMANIRENAS, SpeakerPortraitId.COMMANDER_PIYE -> Color.rgb(255, 200, 61)
            SpeakerPortraitId.SCOUT_OSMAN -> Color.rgb(66, 226, 168)
            SpeakerPortraitId.BOSS_SOBEK -> Color.rgb(0, 229, 255)
            SpeakerPortraitId.BOSS_EFREET -> Color.rgb(255, 110, 48)
            SpeakerPortraitId.BOSS_SORCERER -> Color.rgb(212, 128, 255)
            else -> Color.rgb(255, 58, 92)
        }
        c.drawCircle(cx, 105f, 88f, aaPaint().apply {
            shader = RadialGradient(cx, 105f, 88f, Color.argb(95, Color.red(glowCol), Color.green(glowCol), Color.blue(glowCol)), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        })

        val armorCol = when (id) {
            SpeakerPortraitId.COMMANDER_PIYE -> Color.rgb(34, 72, 134)
            SpeakerPortraitId.QUEEN_AMANIRENAS -> Color.rgb(172, 24, 84)
            SpeakerPortraitId.SCOUT_OSMAN -> Color.rgb(42, 110, 78)
            SpeakerPortraitId.BOSS_SPHINX -> Color.rgb(188, 126, 62)
            SpeakerPortraitId.BOSS_SOBEK -> Color.rgb(36, 152, 136)
            SpeakerPortraitId.BOSS_EFREET -> Color.rgb(186, 36, 46)
            SpeakerPortraitId.BOSS_SHARK -> Color.rgb(52, 146, 186)
            SpeakerPortraitId.BOSS_SORCERER -> Color.rgb(112, 42, 178)
            else -> Color.rgb(68, 20, 102)
        }
        val goldGrad = LinearGradient(40f, 40f, 200f, 200f, Color.rgb(255, 228, 112), Color.rgb(182, 104, 16), Shader.TileMode.CLAMP)
        val skinGrad = LinearGradient(70f, 50f, 160f, 160f, Color.rgb(126, 70, 44), Color.rgb(68, 34, 22), Shader.TileMode.CLAMP)

        // Shoulders + Gold Collar
        val shoulders = Path().apply {
            moveTo(22f, 240f); quadTo(36f, 156f, cx, 152f); quadTo(204f, 156f, 218f, 240f); close()
        }
        c.drawPath(shoulders, aaPaint(armorCol)); c.drawPath(shoulders, ink)
        val collar = Path().apply {
            moveTo(56f, 162f); quadTo(cx, 148f, 184f, 162f); lineTo(168f, 194f); lineTo(72f, 194f); close()
        }
        c.drawPath(collar, aaPaint().apply { shader = goldGrad }); c.drawPath(collar, ink)

        // Neck + Sculpted Bust Face
        c.drawRect(RectF(cx - 22f, 128f, cx + 22f, 166f), aaPaint().apply {
            if (isBoss) color = armorCol else shader = skinGrad
        })
        val head = Path().apply {
            moveTo(cx - 44f, 74f); quadTo(cx, 48f, cx + 44f, 74f)
            quadTo(cx + 46f, 126f, cx, 148f)
            quadTo(cx - 46f, 126f, cx - 44f, 74f); close()
        }
        c.drawPath(head, aaPaint().apply {
            if (isBoss) color = armorCol else shader = skinGrad
        })
        c.drawPath(head, ink)

        // Nose bridge, brows, mouth & expressive eyes
        c.drawLine(cx, 88f, cx, 114f, outlinePaint(3.0f, Color.rgb(34, 14, 12)))
        c.drawLine(cx - 14f, 128f, cx + 14f, 128f, outlinePaint(3.0f, Color.rgb(34, 14, 12)))
        c.drawLine(cx - 32f, 84f, cx - 10f, 90f, outlinePaint(4.5f, Color.rgb(18, 8, 12)))
        c.drawLine(cx + 32f, 84f, cx + 10f, 90f, outlinePaint(4.5f, Color.rgb(18, 8, 12)))
        c.drawOval(RectF(cx - 30f, 92f, cx - 10f, 104f), aaPaint(if (isBoss) glowCol else Color.WHITE))
        c.drawOval(RectF(cx + 10f, 92f, cx + 30f, 104f), aaPaint(if (isBoss) glowCol else Color.WHITE))
        if (!isBoss) {
            c.drawCircle(cx - 20f, 98f, 4.2f, aaPaint(Color.rgb(28, 14, 12)))
            c.drawCircle(cx + 20f, 98f, 4.2f, aaPaint(Color.rgb(28, 14, 12)))
        }

        // Headgear (Crown / Turban / Boss Horns)
        if (isBoss) {
            val lHorn = Path().apply { moveTo(cx - 38f, 72f); quadTo(cx - 88f, 44f, cx - 78f, 12f); quadTo(cx - 56f, 42f, cx - 26f, 60f); close() }
            val rHorn = Path().apply { moveTo(cx + 38f, 72f); quadTo(cx + 88f, 44f, cx + 78f, 12f); quadTo(cx + 56f, 42f, cx + 26f, 60f); close() }
            c.drawPath(lHorn, aaPaint().apply { shader = goldGrad }); c.drawPath(lHorn, ink)
            c.drawPath(rHorn, aaPaint().apply { shader = goldGrad }); c.drawPath(rHorn, ink)
            c.drawRoundRect(RectF(cx - 48f, 52f, cx + 48f, 76f), 8f, 8f, aaPaint().apply { shader = goldGrad })
            c.drawRoundRect(RectF(cx - 48f, 52f, cx + 48f, 76f), 8f, 8f, ink)
        } else if (id == SpeakerPortraitId.SCOUT_OSMAN) {
            val turban = Path().apply {
                moveTo(cx - 54f, 82f); quadTo(cx - 56f, 22f, cx, 22f)
                quadTo(cx + 56f, 22f, cx + 54f, 82f); quadTo(cx, 66f, cx - 54f, 82f); close()
            }
            c.drawPath(turban, aaPaint(Color.rgb(245, 238, 220))); c.drawPath(turban, ink)
        } else {
            val crown = Path().apply {
                moveTo(cx - 48f, 78f); lineTo(cx - 44f, 36f); lineTo(cx - 18f, 52f)
                lineTo(cx, 24f); lineTo(cx + 18f, 52f); lineTo(cx + 44f, 36f); lineTo(cx + 48f, 78f); close()
            }
            c.drawPath(crown, aaPaint().apply { shader = goldGrad }); c.drawPath(crown, ink)
            c.drawCircle(cx, 56f, 8f, aaPaint(glowCol)); c.drawCircle(cx, 56f, 8f, outlinePaint(2f))
        }
        return bmp.asImageBitmap()
    }

    // -------------------------------------------------------------------------
    // 5. ARCHITECTURAL STONE TILES, PROPS & TEMPLE PORTALS (Zero Boxiness)
    // -------------------------------------------------------------------------
    private fun bakeStoneTile(withGoldTrim: Boolean): ImageBitmap {
        val w = 160
        val h = 64
        val (bmp, c) = newBitmap(w, h)
        val stoneGrad = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(198, 150, 96), Color.rgb(92, 62, 42), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), aaPaint().apply { shader = stoneGrad })

        // Chiseled Ashlar Masonry Blocks with beveled top/shadow bottom
        val rows = listOf(12f to 36f, 38f to 62f)
        rows.forEachIndexed { rIdx, (ry1, ry2) ->
            val offset = if (rIdx == 1) 24f else 0f
            var bx = -offset
            while (bx < w) {
                val r = RectF(bx + 2f, ry1, bx + 48f, ry2)
                c.drawRoundRect(r, 4f, 4f, aaPaint(Color.argb(36, 255, 224, 168)))
                c.drawRoundRect(r, 4f, 4f, outlinePaint(2.0f, Color.argb(120, 32, 16, 12)))
                bx += 50f
            }
        }
        // Top Carved Cornice Trim
        val topRim = if (withGoldTrim) Color.rgb(255, 204, 72) else Color.rgb(240, 198, 128)
        c.drawRect(0f, 0f, w.toFloat(), 10f, aaPaint(topRim))
        c.drawLine(0f, 10f, w.toFloat(), 10f, outlinePaint(2.2f, Color.rgb(44, 24, 16)))
        return bmp.asImageBitmap()
    }

    private fun bakeMovingRuneTile(): ImageBitmap {
        val w = 144
        val h = 40
        val (bmp, c) = newBitmap(w, h)
        val grad = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(66, 48, 108), Color.rgb(28, 18, 52), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 10f, 10f, aaPaint().apply { shader = grad })
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 10f, 10f, outlinePaint(2.5f, Color.rgb(0, 229, 255)))
        c.drawRoundRect(RectF(14f, 12f, w - 14f, 26f), 6f, 6f, aaPaint(Color.rgb(255, 200, 61)))
        return bmp.asImageBitmap()
    }

    private fun bakeCrumblingTile(): ImageBitmap {
        val w = 136
        val h = 44
        val (bmp, c) = newBitmap(w, h)
        val grad = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(184, 126, 78), Color.rgb(98, 56, 32), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 8f, 8f, aaPaint().apply { shader = grad })
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 8f, 8f, outlinePaint(2.4f, Color.rgb(42, 20, 12)))
        // Deep fracture cracks
        c.drawLine(38f, 4f, 48f, 38f, outlinePaint(3.2f, Color.rgb(34, 14, 10)))
        c.drawLine(48f, 22f, 62f, 36f, outlinePaint(2.2f, Color.rgb(34, 14, 10)))
        c.drawLine(96f, 4f, 86f, 40f, outlinePaint(3.2f, Color.rgb(34, 14, 10)))
        return bmp.asImageBitmap()
    }

    private fun bakeBounceDrumTile(): ImageBitmap {
        val w = 128
        val h = 48
        val (bmp, c) = newBitmap(w, h)
        val ink = outlinePaint(2.4f)
        c.drawRoundRect(RectF(10f, 10f, w - 10f, h - 2f), 10f, 10f, aaPaint(Color.rgb(112, 58, 34)))
        c.drawRoundRect(RectF(10f, 10f, w - 10f, h - 2f), 10f, 10f, ink)
        // Stretched golden hide drumhead + crimson zigzags
        c.drawOval(RectF(2f, 2f, w - 2f, 18f), aaPaint(Color.rgb(255, 208, 72)))
        c.drawOval(RectF(2f, 2f, w - 2f, 18f), ink)
        c.drawLine(24f, 18f, 44f, 40f, outlinePaint(3f, Color.rgb(230, 56, 70)))
        c.drawLine(44f, 40f, 64f, 18f, outlinePaint(3f, Color.rgb(230, 56, 70)))
        c.drawLine(64f, 18f, 84f, 40f, outlinePaint(3f, Color.rgb(230, 56, 70)))
        c.drawLine(84f, 40f, 104f, 18f, outlinePaint(3f, Color.rgb(230, 56, 70)))
        return bmp.asImageBitmap()
    }

    private fun bakeClayJar(): ImageBitmap {
        val w = 64
        val h = 76
        val (bmp, c) = newBitmap(w, h)
        val ink = outlinePaint(2.4f, Color.rgb(42, 18, 12))
        val clay = LinearGradient(12f, 14f, 54f, 70f, Color.rgb(226, 134, 62), Color.rgb(122, 54, 24), Shader.TileMode.CLAMP)
        val body = Path().apply {
            moveTo(22f, 14f); lineTo(42f, 14f); lineTo(40f, 24f)
            quadTo(58f, 44f, 44f, 72f); lineTo(20f, 72f); quadTo(6f, 44f, 24f, 24f); close()
        }
        c.drawPath(body, aaPaint().apply { shader = clay }); c.drawPath(body, ink)
        c.drawRoundRect(RectF(18f, 8f, 46f, 16f), 4f, 4f, aaPaint(Color.rgb(245, 166, 86)))
        c.drawRoundRect(RectF(18f, 8f, 46f, 16f), 4f, 4f, ink)
        c.drawRect(RectF(14f, 40f, 50f, 47f), aaPaint(Color.rgb(255, 200, 61)))
        return bmp.asImageBitmap()
    }

    private fun bakeSupplyCrate(): ImageBitmap {
        val w = 72
        val h = 72
        val (bmp, c) = newBitmap(w, h)
        val ink = outlinePaint(2.4f, Color.rgb(28, 14, 10))
        val wood = LinearGradient(8f, 8f, 64f, 64f, Color.rgb(156, 98, 54), Color.rgb(86, 48, 26), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(6f, 6f, 66f, 66f), 6f, 6f, aaPaint().apply { shader = wood })
        c.drawRoundRect(RectF(6f, 6f, 66f, 66f), 6f, 6f, ink)
        c.drawLine(10f, 10f, 62f, 62f, outlinePaint(5f, Color.rgb(212, 152, 54)))
        c.drawLine(62f, 10f, 10f, 62f, outlinePaint(5f, Color.rgb(212, 152, 54)))
        return bmp.asImageBitmap()
    }

    private fun bakeObelisk(active: Boolean): ImageBitmap {
        val w = 84
        val h = 132
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.5f
        val ink = outlinePaint(2.4f)
        val stone = LinearGradient(18f, 14f, 66f, 130f, Color.rgb(112, 86, 132), Color.rgb(44, 30, 62), Shader.TileMode.CLAMP)
        val ob = Path().apply {
            moveTo(cx - 22f, 128f); lineTo(cx - 14f, 34f); lineTo(cx, 12f)
            lineTo(cx + 14f, 34f); lineTo(cx + 22f, 128f); close()
        }
        c.drawPath(ob, aaPaint().apply { shader = stone }); c.drawPath(ob, ink)
        val cap = Path().apply { moveTo(cx - 14f, 34f); lineTo(cx, 12f); lineTo(cx + 14f, 34f); close() }
        c.drawPath(cap, aaPaint(if (active) Color.rgb(255, 208, 72) else Color.rgb(142, 152, 168))); c.drawPath(cap, ink)
        c.drawRoundRect(RectF(cx - 4f, 44f, cx + 4f, 114f), 3f, 3f, aaPaint(if (active) Color.rgb(0, 229, 255) else Color.rgb(112, 120, 142)))
        return bmp.asImageBitmap()
    }

    private fun bakeTemplePortal(unlocked: Boolean): ImageBitmap {
        val w = 136
        val h = 196
        val (bmp, c) = newBitmap(w, h)
        val cx = w * 0.5f
        val ink = outlinePaint(2.8f)
        val pillar = LinearGradient(12f, 12f, 124f, 192f, Color.rgb(218, 162, 74), Color.rgb(104, 62, 32), Shader.TileMode.CLAMP)

        // Two Winged Kushite Pylon Towers
        val lTower = Path().apply { moveTo(12f, 192f); lineTo(20f, 34f); lineTo(46f, 34f); lineTo(48f, 192f); close() }
        val rTower = Path().apply { moveTo(88f, 192f); lineTo(90f, 34f); lineTo(116f, 34f); lineTo(124f, 192f); close() }
        c.drawPath(lTower, aaPaint().apply { shader = pillar }); c.drawPath(lTower, ink)
        c.drawPath(rTower, aaPaint().apply { shader = pillar }); c.drawPath(rTower, ink)
        // Winged Sun Lintel
        c.drawRoundRect(RectF(6f, 14f, w - 6f, 40f), 8f, 8f, aaPaint().apply { shader = pillar })
        c.drawRoundRect(RectF(6f, 14f, w - 6f, 40f), 8f, 8f, ink)
        c.drawCircle(cx, 27f, 9f, aaPaint(if (unlocked) Color.rgb(0, 229, 255) else Color.rgb(230, 56, 70)))

        // Swirling Inner Gate
        val inner = RadialGradient(cx, 118f, 54f, if (unlocked) Color.rgb(190, 255, 255) else Color.rgb(72, 22, 66), if (unlocked) Color.rgb(0, 140, 212) else Color.rgb(22, 8, 32), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(44f, 42f, 92f, 192f), 22f, 22f, aaPaint().apply { shader = inner })
        return bmp.asImageBitmap()
    }

    private fun bakeMudHouse(): ImageBitmap {
        val w = 180
        val h = 156
        val (bmp, c) = newBitmap(w, h)
        val ink = outlinePaint(2.6f, Color.rgb(36, 18, 12))
        val adobe = LinearGradient(12f, 24f, 168f, 154f, Color.rgb(196, 140, 88), Color.rgb(112, 68, 42), Shader.TileMode.CLAMP)
        val wall = Path().apply {
            moveTo(14f, 152f); lineTo(18f, 48f); quadTo(90f, 22f, 162f, 48f); lineTo(166f, 152f); close()
        }
        c.drawPath(wall, aaPaint().apply { shader = adobe }); c.drawPath(wall, ink)
        // Nubian Geometric Frieze
        c.drawRect(RectF(18f, 52f, 162f, 64f), aaPaint(Color.rgb(245, 236, 216)))
        for (tx in 26..148 step 20) {
            c.drawCircle(tx.toFloat(), 58f, 4f, aaPaint(Color.rgb(218, 52, 64)))
        }
        // Arched Warm Lantern Doorway
        val door = Path().apply {
            moveTo(64f, 152f); lineTo(64f, 102f); quadTo(90f, 76f, 116f, 102f); lineTo(116f, 152f); close()
        }
        c.drawPath(door, aaPaint(Color.rgb(24, 12, 22))); c.drawPath(door, ink)
        c.drawCircle(90f, 122f, 18f, aaPaint().apply {
            shader = RadialGradient(90f, 122f, 18f, Color.argb(120, 255, 168, 46), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        })
        return bmp.asImageBitmap()
    }

    private fun bakePalaceArch(): ImageBitmap {
        val w = 156
        val h = 200
        val (bmp, c) = newBitmap(w, h)
        val ink = outlinePaint(2.6f)
        val stone = LinearGradient(10f, 10f, 146f, 198f, Color.rgb(214, 166, 98), Color.rgb(112, 74, 46), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(14f, 26f, 44f, 198f), 4f, 4f, aaPaint().apply { shader = stone })
        c.drawRoundRect(RectF(14f, 26f, 44f, 198f), 4f, 4f, ink)
        c.drawRoundRect(RectF(112f, 26f, 142f, 198f), 4f, 4f, aaPaint().apply { shader = stone })
        c.drawRoundRect(RectF(112f, 26f, 142f, 198f), 4f, 4f, ink)
        c.drawRoundRect(RectF(4f, 8f, 152f, 32f), 6f, 6f, aaPaint(Color.rgb(255, 200, 61)))
        c.drawRoundRect(RectF(4f, 8f, 152f, 32f), 6f, 6f, ink)
        return bmp.asImageBitmap()
    }
}
