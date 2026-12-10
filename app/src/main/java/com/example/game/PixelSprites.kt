package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.ceil

object PixelSprites {

    // Palette legend for Hero:
    // . = transparent
    // W = White Emama / Jallabiya (#F8F9FA)
    // S = Cream shadow (#D8D3C8)
    // G = Kush Gold (#FFC83D)
    // A = Amber Trim (#FF9529)
    // D = Dark Nubian Skin (#4A2C2A)
    // C = Glowing Cyan Eye (#00E5FF)
    // R = Crimson Cape/Sash (#E63946)
    // B = Dark Boots/Outline (#1A1025)
    private val heroPalette = mapOf(
        'W' to Color(0xFFFDF6E3),
        'S' to Color(0xFFD5CCB8),
        'G' to Color(0xFFFFC83D),
        'A' to Color(0xFFFF9529),
        'D' to Color(0xFF4A251B),
        'C' to Color(0xFF00E5FF),
        'R' to Color(0xFFE63946),
        'B' to Color(0xFF1A1025)
    )

    private val heroIdle = arrayOf(
        "....WWWWWW..",
        "...WWWWWWWW.",
        "...WWGGGGWW.",
        "...WWDDDDWW.",
        "...SDDCCDD..",
        "....DDDDD...",
        "..RRGGGGGR..",
        ".RRRWWWWWR..",
        ".RRWWWWWWWR.",
        "..RWWGGGWR..",
        "..RWWSSWWR..",
        "...WW..WW...",
        "...SS..SS...",
        "...BB..BB..."
    )

    private val heroRun1 = arrayOf(
        "....WWWWWW..",
        "...WWWWWWWW.",
        "...WWGGGGWW.",
        "...WWDDDDWW.",
        "...SDDCCDD..",
        "....DDDDD...",
        ".RRRGGGGGR..",
        "RRR.WWWWWR..",
        "RR..WWWWW...",
        "....WGGGWR..",
        "...WW..SS...",
        "..WW....WW..",
        "..BB....SS..",
        "........BB.."
    )

    private val heroRun2 = arrayOf(
        "....WWWWWW..",
        "...WWWWWWWW.",
        "...WWGGGGWW.",
        "...WWDDDDWW.",
        "...SDDCCDD..",
        "....DDDDD...",
        "..RRGGGGGR..",
        ".RRRWWWWWRR.",
        ".RR.WWWWWR..",
        "...WWGGGWR..",
        "...SS..WW...",
        "....WW..BB..",
        "....BB......",
        "............"
    )

    private val heroJump = arrayOf(
        "....WWWWWW..",
        "...WWWWWWWW.",
        "...WWGGGGWW.",
        "...WWDDDDWW.",
        "...SDDCCDD..",
        "....DDDDD...",
        ".RRRGGGGGRR.",
        "RRR.WWWWWRRR",
        "....WWWWW...",
        "...WWGGGWW..",
        "..WW....WW..",
        "..BB....BB..",
        "............",
        "............"
    )

    // Scorpion 10x8
    private val scorpionPalette = mapOf(
        'P' to Color(0xFF8E24AA),
        'L' to Color(0xFFCE93D8),
        'E' to Color(0xFFFF2A5F),
        'G' to Color(0xFFFFC83D),
        'B' to Color(0xFF1A1025)
    )
    private val scorpionSprite = arrayOf(
        "......GG..",
        ".......PP.",
        "..LL...PP.",
        ".L..PPPP..",
        ".L.PPPPPE.",
        "..PPPPPPP.",
        "..B.B.B.B.",
        ".........."
    )

    // Shadow Archer 10x12
    private val archerPalette = mapOf(
        'V' to Color(0xFF5A189A),
        'D' to Color(0xFF240046),
        'E' to Color(0xFFFF3366),
        'B' to Color(0xFFFF9F1C),
        'K' to Color(0xFF10002B)
    )
    private val archerSprite = arrayOf(
        "...VVVV...",
        "..VVVVVV..",
        "..VDDEEV..",
        "...DDDD...",
        "..VVVVV.B.",
        ".VVDDDVB..",
        ".V.DDDV.B.",
        "...VVVV...",
        "...D..D...",
        "..KK..KK.."
    )

    // Fire Imp 10x10
    private val impPalette = mapOf(
        'F' to Color(0xFFFF6B35),
        'Y' to Color(0xFFFFD166),
        'R' to Color(0xFFC1121F),
        'E' to Color(0xFFFFFFFF),
        'D' to Color(0xFF370617)
    )
    private val impSprite = arrayOf(
        ".R......R.",
        "RR.FFFF.RR",
        "R.FFFFFF.R",
        "..FFEFEF..",
        "..FFFFFF..",
        "..YYYYYY..",
        "...FFFF...",
        "..FF..FF..",
        ".R......R."
    )

    // Stone Sentinel 12x14
    private val sentinelPalette = mapOf(
        'S' to Color(0xFF8D99AE),
        'D' to Color(0xFF4A5759),
        'G' to Color(0xFFFFC83D),
        'E' to Color(0xFF00E5FF),
        'K' to Color(0xFF2B2D42)
    )
    private val sentinelSprite = arrayOf(
        "..GGGGGGGG..",
        ".GSSSSSSSSG.",
        ".GSSESSESSG.",
        ".GSSSSSSSSG.",
        "..DDDDDDDD..",
        ".SSGGGGGGSS.",
        "KSSDDDDDDSSK",
        "KSSDDDDDDSSK",
        "KSSGGGGGGSSK",
        ".SSDDDDDDSS.",
        "..DDD..DDD..",
        "..KKK..KKK.."
    )

    // Boss 16x16 generic royal monster frame tinted by BossType colors
    private val bossGrid = arrayOf(
        "...CC......CC...",
        "..CCCC....CCCC..",
        "..CCCCCCCCCCCC..",
        ".CPPPPPPPPPPPPC.",
        ".CPPEEEPPPEEEPC.",
        ".CPPPPPPPPPPPPC.",
        ".CCPPGGGGGGPPCC.",
        "..PPPPPPPPPPPP..",
        ".CCPPPPPPPPPPCC.",
        "CCPPPPGGGGPPPPCC",
        "CPPPPPPPPPPPPPPC",
        ".CPPPPGGGGPPPPC.",
        "..PPPP....PPPP..",
        "..CCCC....CCCC..",
        ".KKKKK....KKKKK."
    )

    private val coinGrid = arrayOf(
        "..GGGG..",
        ".GYYYYG.",
        "GYGGGGYG",
        "GYGWWGYG",
        "GYGGGGYG",
        ".GYYYYG.",
        "..GGGG.."
    )

    private val gemGrid = arrayOf(
        "...CC...",
        "..CWWC..",
        ".CCCCCC.",
        "CCCCCCCC",
        ".CCCCCC.",
        "..CCCC..",
        "...CC..."
    )

    private val heartGrid = arrayOf(
        ".RR..RR.",
        "RWRRRWRR",
        "RRRRRRRR",
        "RRRRRRRR",
        ".RRRRRR.",
        "..RRRR..",
        "...RR..."
    )

    fun drawHero(
        scope: DrawScope,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        facingRight: Boolean,
        isGrounded: Boolean,
        isDashing: Boolean,
        animTime: Float,
        isMoving: Boolean,
        alpha: Float = 1f,
        spearSwingProgress: Float = 0f
    ) {
        val grid = when {
            !isGrounded || isDashing -> heroJump
            isMoving -> if ((animTime * 10f).toInt() % 2 == 0) heroRun1 else heroRun2
            else -> heroIdle
        }
        drawPixelGrid(scope, grid, heroPalette, x, y, w, h, facingRight, alpha)

        // Draw Golden Spear held or thrusting
        val spearOffset = if (spearSwingProgress > 0f) (1f - spearSwingProgress) * 26f else 0f
        val dir = if (facingRight) 1f else -1f
        val startX = if (facingRight) x + w * 0.65f + spearOffset else x + w * 0.35f - spearOffset
        val spearY = y + h * 0.48f
        val shaftLen = 30f
        scope.drawRect(
            color = Color(0xFFFFC83D).copy(alpha = alpha),
            topLeft = Offset(if (dir > 0) startX else startX - shaftLen, spearY - 2f),
            size = Size(shaftLen, 4f)
        )
        // Glowing spear tip
        val tipX = startX + dir * shaftLen
        scope.drawRect(
            color = Color(0xFF00E5FF).copy(alpha = alpha),
            topLeft = Offset(if (dir > 0) tipX else tipX - 9f, spearY - 4f),
            size = Size(9f, 8f)
        )
    }

    fun drawEnemy(
        scope: DrawScope,
        type: EnemyType,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        facingRight: Boolean,
        hitFlash: Float
    ) {
        val (grid, pal) = when (type) {
            EnemyType.SCORPION -> scorpionSprite to scorpionPalette
            EnemyType.SHADOW_ARCHER -> archerSprite to archerPalette
            EnemyType.FIRE_IMP -> impSprite to impPalette
            EnemyType.STONE_SENTINEL -> sentinelSprite to sentinelPalette
        }
        drawPixelGrid(scope, grid, pal, x, y, w, h, facingRight, if (hitFlash > 0f) 0.55f else 1f)
    }

    fun drawBoss(
        scope: DrawScope,
        bossType: BossType,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        facingRight: Boolean,
        enraged: Boolean,
        hitFlash: Float
    ) {
        val palette = mapOf(
            'P' to if (hitFlash > 0f) Color.White else bossType.primaryColor,
            'C' to if (enraged) Color(0xFFFF2A5F) else bossType.glowColor,
            'E' to if (enraged) Color.Yellow else Color.White,
            'G' to Color(0xFFFFC83D),
            'K' to Color(0xFF14091E)
        )
        drawPixelGrid(scope, bossGrid, palette, x, y, w, h, facingRight, 1f)
    }

    fun drawCollectible(scope: DrawScope, type: CollectibleType, x: Float, y: Float, size: Float) {
        when (type) {
            CollectibleType.COIN -> drawPixelGrid(
                scope,
                coinGrid,
                mapOf(
                    'G' to Color(0xFFFF9529),
                    'Y' to Color(0xFFFFD166),
                    'W' to Color(0xFFFFF8D6)
                ),
                x, y, size, size, true, 1f
            )
            CollectibleType.GEM -> drawPixelGrid(
                scope,
                gemGrid,
                mapOf(
                    'C' to Color(0xFF00E5FF),
                    'W' to Color(0xFFE0FBFC)
                ),
                x, y, size, size, true, 1f
            )
            CollectibleType.HEART -> drawPixelGrid(
                scope,
                heartGrid,
                mapOf(
                    'R' to Color(0xFFE63946),
                    'W' to Color(0xFFFFCCD5)
                ),
                x, y, size, size, true, 1f
            )
        }
    }

    private fun drawPixelGrid(
        scope: DrawScope,
        grid: Array<String>,
        palette: Map<Char, Color>,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        facingRight: Boolean,
        alpha: Float
    ) {
        val rows = grid.size
        val cols = grid[0].length
        val pxW = width / cols
        val pxH = height / rows
        val drawW = ceil(pxW)
        val drawH = ceil(pxH)

        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until cols) {
                val ch = rowStr[if (facingRight) c else (cols - 1 - c)]
                if (ch == '.') continue
                val color = palette[ch] ?: continue
                scope.drawRect(
                    color = if (alpha < 1f) color.copy(alpha = alpha) else color,
                    topLeft = Offset(x + c * pxW, y + r * pxH),
                    size = Size(drawW, drawH)
                )
            }
        }
    }
}
