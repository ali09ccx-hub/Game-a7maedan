package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.PlayerProfile
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class TouchInputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpJustPressed: Boolean = false,
    val jumpHeld: Boolean = false,
    val dashJustPressed: Boolean = false,
    val attackJustPressed: Boolean = false
)

data class RuntimePlatform(
    val base: LevelPlatform,
    var x: Float,
    var y: Float,
    var prevX: Float,
    var prevY: Float,
    var crumbleTimer: Float = -1f, // -1 idle, >0 shaking, 0 broken
    var brokenRespawnTimer: Float = 0f,
    var isVisible: Boolean = true,
    var disappearCycle: Float = 0f
)

data class RuntimeEnemy(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    val w: Float = 32f,
    val h: Float = 34f,
    val patrolLeft: Float,
    val patrolRight: Float,
    var dir: Float = 1f,
    var hp: Int,
    val maxHp: Int,
    var shootCooldown: Float = 1.6f,
    var hitFlash: Float = 0f,
    var alive: Boolean = true,
    var phase: Float = 0f
)

data class RuntimeBoss(
    val type: BossType,
    var x: Float,
    var y: Float,
    val w: Float = 86f,
    val h: Float = 86f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    var facingRight: Boolean = false,
    var actionTimer: Float = 1.6f,
    var patternIndex: Int = 0,
    var hitFlash: Float = 0f,
    var alive: Boolean = true
)

data class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val w: Float,
    val h: Float,
    val fromPlayer: Boolean,
    val damage: Int,
    val color: Color,
    var life: Float = 1.8f
)

data class PixelParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    val maxLife: Float
)

data class AfterImage(
    val x: Float,
    val y: Float,
    val facingRight: Boolean,
    var life: Float
)

data class GameRenderSnapshot(
    val level: LevelData,
    val playerX: Float,
    val playerY: Float,
    val playerW: Float,
    val playerH: Float,
    val facingRight: Boolean,
    val isGrounded: Boolean,
    val isDashing: Boolean,
    val isMoving: Boolean,
    val spearSwingTimer: Float,
    val invulnTimer: Float,
    val hearts: Int,
    val maxHearts: Int,
    val shieldHits: Int,
    val dashCooldownRatio: Float,
    val coinsInRun: Long,
    val gemsInRun: Long,
    val killsInRun: Long,
    val deathsInRun: Long,
    val elapsedMs: Long,
    val worldTime: Float,
    val cameraX: Float,
    val cameraY: Float,
    val screenShake: Float,
    val platforms: List<RuntimePlatform>,
    val hazards: List<Pair<LevelHazard, Pair<Float, Float>>>,
    val hazardPopupActive: Boolean,
    val collectibles: List<LevelCollectible>,
    val collectedIds: Set<Int>,
    val activeCheckpointId: Int?,
    val enemies: List<RuntimeEnemy>,
    val boss: RuntimeBoss?,
    val projectiles: List<Projectile>,
    val particles: List<PixelParticle>,
    val afterImages: List<AfterImage>,
    val isDeadOverlay: Boolean,
    val deathQuip: String,
    val isStageClear: Boolean,
    val bossBannerText: String?
)

class GameEngine(
    val level: LevelData,
    private val profile: PlayerProfile,
    private val sound: PixelSoundEngine,
    private val onDeathTriggered: () -> Unit,
    private val onStageCleared: (coins: Long, gems: Long, kills: Long, deaths: Long, elapsedMs: Long, stars: Int) -> Unit
) {
    private val playerW = 30f
    private val playerH = 42f

    private var playerX = level.spawnX
    private var playerY = level.spawnY
    private var vx = 0f
    private var vy = 0f
    private var facingRight = true

    private var respawnX = level.spawnX
    private var respawnY = level.spawnY
    private var activeCheckpointId: Int? = null

    private var isGrounded = false
    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    private var jumpsRemaining = 2

    private var dashTimer = 0f
    private var dashCooldownTimer = 0f
    private var spearCooldownTimer = 0f
    private var spearSwingTimer = 0f
    private var invulnTimer = 0f

    private val maxHearts = profile.maxHearts()
    private var hearts = maxHearts
    private var shieldHits = profile.shieldHitsPerStage()

    private var coinsInRun = 0L
    private var gemsInRun = 0L
    private var killsInRun = 0L
    private var deathsInRun = 0L
    private var elapsedMs = 0L
    private var worldTime = 0f
    private var screenShake = 0f

    private var deadTimer = 0f
    private var deathQuip = ""
    private var stageCleared = false

    private var cameraX = 0f
    private var cameraY = 0f

    private var bossBannerTimer = if (level.bossType != null) 3.4f else 0f

    private val platforms = level.platforms.map {
        RuntimePlatform(base = it, x = it.x, y = it.y, prevX = it.x, prevY = it.y)
    }

    private val enemies = level.enemies.map {
        RuntimeEnemy(
            id = it.id,
            type = it.type,
            x = it.startX,
            y = it.startY,
            patrolLeft = it.patrolLeft,
            patrolRight = it.patrolRight,
            hp = it.hp,
            maxHp = it.hp,
            phase = it.id * 0.7f
        )
    }.toMutableList()

    private var boss: RuntimeBoss? = level.bossType?.let { b ->
        RuntimeBoss(
            type = b,
            x = level.worldWidth - 220f,
            y = 474f,
            hp = b.maxHp,
            maxHp = b.maxHp
        )
    }

    private val collectedIds = mutableSetOf<Int>()
    private val projectiles = mutableListOf<Projectile>()
    private val particles = mutableListOf<PixelParticle>()
    private val afterImages = mutableListOf<AfterImage>()

    private val rng = Random(level.stageNumber * 997)

    init {
        if (level.bossType != null) {
            sound.playBossRoar()
        }
    }

    fun step(dtRaw: Float, input: TouchInputState, viewportAspectRatio: Float = 1.9f) {
        if (stageCleared) return
        val dt = dtRaw.coerceIn(0.001f, 0.033f)
        worldTime += dt
        screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        bossBannerTimer = (bossBannerTimer - dt).coerceAtLeast(0f)

        // Ambient particles (sand/embers/wind)
        if (rng.nextFloat() < 0.32f) {
            spawnAmbientParticle()
        }
        updateParticles(dt)
        updateAfterImages(dt)

        if (deadTimer > 0f) {
            deadTimer -= dt
            if (deadTimer <= 0f) {
                respawnPlayer()
            }
            return
        }

        elapsedMs += (dt * 1000f).toLong()
        updatePlatforms(dt)
        updatePlayer(dt, input)
        updateEnemies(dt)
        updateBoss(dt)
        updateProjectiles(dt)
        checkCollectiblesAndCheckpoints()
        checkHazards()
        checkGoal()

        // Smooth landscape camera tracking
        val viewH = 480f
        val viewW = (viewH * viewportAspectRatio.coerceIn(1.3f, 2.5f))
        val targetCamX = (playerX - viewW * 0.35f).coerceIn(0f, (level.worldWidth - viewW).coerceAtLeast(0f))
        val targetCamY = (playerY - viewH * 0.56f).coerceIn(0f, (level.worldHeight - viewH).coerceAtLeast(0f))
        cameraX += (targetCamX - cameraX) * (dt * 9.0f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 7.0f).coerceAtMost(1f)
    }

    private fun updatePlatforms(dt: Float) {
        for (p in platforms) {
            p.prevX = p.x
            p.prevY = p.y
            when (p.base.type) {
                PlatformType.MOVING -> {
                    val s = sin(worldTime * p.base.moveSpeed + p.base.phaseOffset)
                    p.x = p.base.x + (s * 0.5f + 0.5f) * p.base.moveDx
                    p.y = p.base.y + (s * 0.5f + 0.5f) * p.base.moveDy
                }
                PlatformType.CRUMBLING -> {
                    if (p.crumbleTimer > 0f) {
                        p.crumbleTimer -= dt
                        if (p.crumbleTimer <= 0f) {
                            p.crumbleTimer = 0f
                            p.isVisible = false
                            p.brokenRespawnTimer = 2.4f
                            spawnBurst(p.x + p.base.width / 2f, p.y, level.biome.groundHighlight, 10)
                        }
                    } else if (!p.isVisible) {
                        p.brokenRespawnTimer -= dt
                        if (p.brokenRespawnTimer <= 0f) {
                            p.isVisible = true
                            p.crumbleTimer = -1f
                        }
                    }
                }
                PlatformType.DISAPPEARING -> {
                    p.disappearCycle = (worldTime + p.base.phaseOffset) % 3.4f
                    p.isVisible = p.disappearCycle < 2.25f
                }
                else -> {}
            }
        }
    }

    private fun updatePlayer(dt: Float, input: TouchInputState) {
        dashCooldownTimer = (dashCooldownTimer - dt).coerceAtLeast(0f)
        spearCooldownTimer = (spearCooldownTimer - dt).coerceAtLeast(0f)
        spearSwingTimer = (spearSwingTimer - dt).coerceAtLeast(0f)
        invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)

        if (input.jumpJustPressed) {
            jumpBufferTimer = 0.14f
        } else {
            jumpBufferTimer = (jumpBufferTimer - dt).coerceAtLeast(0f)
        }

        val moveMult = profile.moveSpeedMultiplier()
        val maxSpeed = 245f * moveMult

        // Dash activation
        if (input.dashJustPressed && dashCooldownTimer <= 0f && dashTimer <= 0f) {
            val dashLevel = profile.dashMasteryLevel.toInt()
            dashTimer = 0.16f + dashLevel * 0.015f
            dashCooldownTimer = profile.dashCooldownSec()
            invulnTimer = maxOf(invulnTimer, 0.22f + dashLevel * 0.04f)
            vx = (if (facingRight) 1f else -1f) * (570f + dashLevel * 35f)
            vy = 0f
            sound.playDash()
            spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFF00E5FF), 8)
        }

        // Spear attack
        if (input.attackJustPressed && spearCooldownTimer <= 0f) {
            spearCooldownTimer = 0.26f
            spearSwingTimer = 0.20f
            sound.playSpear()
            val dir = if (facingRight) 1f else -1f
            val dmg = profile.spearDamage()
            projectiles.add(
                Projectile(
                    x = if (facingRight) playerX + playerW else playerX - 24f,
                    y = playerY + playerH * 0.38f,
                    vx = dir * (480f + profile.spearPowerLevel * 35f),
                    vy = 0f,
                    w = 24f,
                    h = 8f,
                    fromPlayer = true,
                    damage = dmg,
                    color = Color(0xFFFFC83D),
                    life = 0.65f + profile.spearPowerLevel * 0.08f
                )
            )
        }

        if (dashTimer > 0f) {
            dashTimer -= dt
            vy = 0f
            if (rng.nextFloat() < 0.65f) {
                afterImages.add(AfterImage(playerX, playerY, facingRight, 0.2f))
            }
        } else {
            val moveDir = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
            if (moveDir != 0f) {
                facingRight = moveDir > 0f
            }

            // Slippery Nile momentum vs crisp ground control
            val standingSlippery = isGrounded && platforms.any {
                it.isVisible && it.base.type == PlatformType.SLIPPERY &&
                    playerX + playerW > it.x && playerX < it.x + it.base.width &&
                    abs((playerY + playerH) - it.y) < 4f
            }
            val accel = if (standingSlippery) 5.2f else if (isGrounded) 18f else 11.5f
            val targetVx = moveDir * maxSpeed + level.windStrength * (if (isGrounded) 0.22f else 0.72f)
            vx += (targetVx - vx) * (dt * accel).coerceAtMost(1f)

            // Gravity
            vy += 1480f * dt
            // Variable jump cut when button released early
            if (!input.jumpHeld && vy < -210f) {
                vy += 1200f * dt
            }
            vy = vy.coerceAtMost(780f)
        }

        // Coyote & Jump Buffer execution
        if (isGrounded) {
            coyoteTimer = 0.11f
            jumpsRemaining = 2
        } else {
            coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
        }

        if (jumpBufferTimer > 0f) {
            if (coyoteTimer > 0f) {
                vy = -565f
                isGrounded = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
                jumpsRemaining = 1
                sound.playJump()
                spawnBurst(playerX + playerW / 2f, playerY + playerH, Color(0xFFFDF6E3), 6)
            } else if (jumpsRemaining > 0) {
                vy = -520f
                jumpsRemaining--
                jumpBufferTimer = 0f
                sound.playJump()
                spawnBurst(playerX + playerW / 2f, playerY + playerH, Color(0xFF00E5FF), 7)
            }
        }

        // Move X and resolve solid walls
        playerX += vx * dt
        playerX = playerX.coerceIn(4f, level.worldWidth - playerW - 4f)

        // Move Y and resolve platform landings
        val prevBottom = playerY + playerH
        playerY += vy * dt
        isGrounded = false

        for (p in platforms) {
            if (!p.isVisible) continue
            val overlapsX = playerX + playerW - 4f > p.x && playerX + 4f < p.x + p.base.width
            if (!overlapsX) continue

            // Landing on top of platform
            if (vy >= 0f && prevBottom <= p.y + 14f && playerY + playerH >= p.y) {
                playerY = p.y - playerH
                if (p.base.type == PlatformType.BOUNCE_DRUM) {
                    vy = -820f
                    jumpsRemaining = 2
                    isGrounded = false
                    sound.playDrum()
                    screenShake = 4f
                    spawnBurst(playerX + playerW / 2f, p.y, Color(0xFFFFC83D), 10)
                } else {
                    vy = 0f
                    isGrounded = true
                    // Carry player on moving platform
                    playerX += (p.x - p.prevX)
                    playerY += (p.y - p.prevY)
                    // Trigger crumbling stone
                    if (p.base.type == PlatformType.CRUMBLING && p.crumbleTimer < 0f) {
                        p.crumbleTimer = (0.46f - (level.stageNumber / 120f) * 0.14f).coerceAtLeast(0.28f)
                    }
                }
            }
        }

        // Fall out of world
        if (playerY > level.worldHeight + 40f) {
            killPlayerInstant()
        }
    }

    private fun updateEnemies(dt: Float) {
        for (e in enemies) {
            if (!e.alive) continue
            e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            e.phase += dt

            when (e.type) {
                EnemyType.SCORPION, EnemyType.STONE_SENTINEL -> {
                    e.x += e.dir * e.type.speed * dt
                    if (e.x <= e.patrolLeft) {
                        e.x = e.patrolLeft
                        e.dir = 1f
                    } else if (e.x + e.w >= e.patrolRight) {
                        e.x = e.patrolRight - e.w
                        e.dir = -1f
                    }
                }
                EnemyType.FIRE_IMP -> {
                    e.x += e.dir * e.type.speed * dt
                    e.y += sin(e.phase * 4.5f) * 48f * dt
                    if (e.x <= e.patrolLeft) {
                        e.x = e.patrolLeft
                        e.dir = 1f
                    } else if (e.x + e.w >= e.patrolRight) {
                        e.x = e.patrolRight - e.w
                        e.dir = -1f
                    }
                }
                EnemyType.SHADOW_ARCHER -> {
                    e.dir = if (playerX >= e.x) 1f else -1f
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f && abs(playerX - e.x) < 420f) {
                        e.shootCooldown = (2.1f - (level.stageNumber / 120f) * 0.8f).coerceAtLeast(1.1f)
                        projectiles.add(
                            Projectile(
                                x = e.x + if (e.dir > 0) e.w else -14f,
                                y = e.y + 12f,
                                vx = e.dir * 270f,
                                vy = 0f,
                                w = 14f,
                                h = 6f,
                                fromPlayer = false,
                                damage = 1,
                                color = Color(0xFFFF2A5F),
                                life = 2.0f
                            )
                        )
                    }
                }
            }

            // Player collision with enemy
            if (rectsOverlap(playerX, playerY, playerW, playerH, e.x, e.y, e.w, e.h)) {
                // Stomp from above kills weak enemies or bounces!
                if (vy > 80f && playerY + playerH < e.y + e.h * 0.55f && e.type != EnemyType.STONE_SENTINEL) {
                    vy = -450f
                    damageEnemy(e, profile.spearDamage() + 1)
                } else {
                    damagePlayer(1)
                }
            }
        }
    }

    private fun updateBoss(dt: Float) {
        val b = boss ?: return
        if (!b.alive) return
        b.hitFlash = (b.hitFlash - dt).coerceAtLeast(0f)

        val enraged = b.hp <= b.maxHp / 2
        val speedScale = if (enraged) 1.38f else 1.0f
        b.facingRight = playerX > b.x + b.w / 2f

        b.actionTimer -= dt
        if (b.actionTimer <= 0f) {
            b.patternIndex = (b.patternIndex + 1) % 3
            b.actionTimer = if (enraged) 1.35f else 2.0f
            sound.playBossRoar()
            when (b.patternIndex) {
                0 -> {
                    // Charge lunge toward player
                    b.vx = (if (b.facingRight) 1f else -1f) * (270f + b.type.stageNumber * 1.1f) * speedScale
                    b.vy = -220f
                }
                1 -> {
                    // Radial / spread projectile barrage
                    val shots = if (enraged) 5 else 3
                    val dir = if (b.facingRight) 1f else -1f
                    for (i in 0 until shots) {
                        val spreadY = (i - shots / 2) * 75f
                        projectiles.add(
                            Projectile(
                                x = b.x + b.w / 2f,
                                y = b.y + b.h * 0.45f,
                                vx = dir * (280f * speedScale),
                                vy = spreadY,
                                w = 16f,
                                h = 16f,
                                fromPlayer = false,
                                damage = 1,
                                color = b.type.glowColor,
                                life = 2.6f
                            )
                        )
                    }
                }
                2 -> {
                    // High leap slam + shockwaves!
                    b.vy = -560f
                    b.vx = (if (b.facingRight) 1f else -1f) * 140f
                }
            }
        }

        b.vy += 1220f * dt
        b.x += b.vx * dt
        b.y += b.vy * dt
        b.vx *= (1f - dt * 1.4f).coerceAtLeast(0.5f)

        // Keep boss inside arena walls & floor
        b.x = b.x.coerceIn(30f, level.worldWidth - b.w - 30f)
        val arenaFloorY = 560f
        if (b.y + b.h >= arenaFloorY) {
            if (b.vy > 360f) {
                screenShake = 8f
                spawnBurst(b.x + b.w / 2f, arenaFloorY, b.type.glowColor, 14)
                // Ground shockwaves left & right
                projectiles.add(
                    Projectile(b.x, arenaFloorY - 18f, -260f * speedScale, 0f, 18f, 18f, false, 1, b.type.glowColor, 1.8f)
                )
                projectiles.add(
                    Projectile(b.x + b.w, arenaFloorY - 18f, 260f * speedScale, 0f, 18f, 18f, false, 1, b.type.glowColor, 1.8f)
                )
            }
            b.y = arenaFloorY - b.h
            b.vy = 0f
        }

        if (rectsOverlap(playerX, playerY, playerW, playerH, b.x + 6f, b.y + 6f, b.w - 12f, b.h - 12f)) {
            damagePlayer(1)
        }
    }

    private fun updateProjectiles(dt: Float) {
        val iterator = projectiles.iterator()
        while (iterator.hasNext()) {
            val pr = iterator.next()
            pr.x += pr.vx * dt
            pr.y += pr.vy * dt
            pr.life -= dt
            if (pr.life <= 0f || pr.x < 0f || pr.x > level.worldWidth) {
                iterator.remove()
                continue
            }

            if (pr.fromPlayer) {
                var hit = false
                for (e in enemies) {
                    if (e.alive && rectsOverlap(pr.x, pr.y, pr.w, pr.h, e.x, e.y, e.w, e.h)) {
                        damageEnemy(e, pr.damage)
                        hit = true
                        break
                    }
                }
                val b = boss
                if (!hit && b != null && b.alive && rectsOverlap(pr.x, pr.y, pr.w, pr.h, b.x, b.y, b.w, b.h)) {
                    b.hp -= pr.damage
                    b.hitFlash = 0.14f
                    sound.playHit()
                    screenShake = 4f
                    spawnBurst(pr.x, pr.y, Color(0xFFFFC83D), 8)
                    if (b.hp <= 0) {
                        b.alive = false
                        killsInRun++
                        gemsInRun += 4L
                        coinsInRun += (120L * profile.coinBonusMultiplier()).toLong()
                        sound.playVictory()
                        screenShake = 14f
                        spawnBurst(b.x + b.w / 2f, b.y + b.h / 2f, b.type.glowColor, 32)
                    }
                    hit = true
                }
                if (hit) iterator.remove()
            } else {
                if (rectsOverlap(pr.x, pr.y, pr.w, pr.h, playerX + 3f, playerY + 3f, playerW - 6f, playerH - 6f)) {
                    damagePlayer(pr.damage)
                    iterator.remove()
                }
            }
        }
    }

    private fun damageEnemy(e: RuntimeEnemy, dmg: Int) {
        e.hp -= dmg
        e.hitFlash = 0.15f
        sound.playHit()
        spawnBurst(e.x + e.w / 2f, e.y + e.h / 2f, Color(0xFFFFC83D), 7)
        if (e.hp <= 0) {
            e.alive = false
            killsInRun++
            coinsInRun += (15L * profile.coinBonusMultiplier()).toLong()
            spawnBurst(e.x + e.w / 2f, e.y + e.h / 2f, Color(0xFFE63946), 14)
        }
    }

    private fun checkCollectiblesAndCheckpoints() {
        val magnetRadius = 26f + profile.amuletLuckLevel * 18f
        for (c in level.collectibles) {
            if (c.id in collectedIds) continue
            val dx = (playerX + playerW / 2f) - c.x
            val dy = (playerY + playerH / 2f) - c.y
            if (dx * dx + dy * dy <= magnetRadius * magnetRadius) {
                collectedIds.add(c.id)
                when (c.type) {
                    CollectibleType.COIN -> {
                        coinsInRun += (10L * profile.coinBonusMultiplier()).toLong()
                        sound.playCoin()
                        spawnBurst(c.x, c.y, Color(0xFFFFD166), 6)
                    }
                    CollectibleType.GEM -> {
                        gemsInRun += 1L
                        sound.playCheckpoint()
                        spawnBurst(c.x, c.y, Color(0xFF00E5FF), 10)
                    }
                    CollectibleType.HEART -> {
                        hearts = (hearts + 1).coerceAtMost(maxHearts)
                        sound.playCoin()
                        spawnBurst(c.x, c.y, Color(0xFFE63946), 8)
                    }
                }
            }
        }

        for (cp in level.checkpoints) {
            if (activeCheckpointId != cp.id &&
                abs((playerX + playerW / 2f) - cp.x) < 34f &&
                abs((playerY + playerH) - cp.y) < 52f
            ) {
                activeCheckpointId = cp.id
                respawnX = cp.x - playerW / 2f
                respawnY = cp.y - playerH - 2f
                sound.playCheckpoint()
                spawnBurst(cp.x, cp.y - 24f, Color(0xFFFFC83D), 14)
            }
        }
    }

    private fun hazardPosition(h: LevelHazard): Pair<Float, Float> {
        val s = sin(worldTime * h.speed + h.phase) * 0.5f + 0.5f
        return (h.x + s * h.moveDx) to (h.y + s * h.moveDy)
    }

    private fun isPopupSpikeActive(): Boolean = (worldTime % 2.6f) < 1.35f

    private fun checkHazards() {
        val popupActive = isPopupSpikeActive()
        for (h in level.hazards) {
            if (h.type == HazardType.POPUP_SPIKE && !popupActive) continue
            val (hx, hy) = hazardPosition(h)
            val pad = if (h.type == HazardType.LAVA_PIT) 0f else 5f
            if (rectsOverlap(
                    playerX + 4f,
                    playerY + 4f,
                    playerW - 8f,
                    playerH - 6f,
                    hx + pad,
                    hy + pad,
                    (h.width - pad * 2).coerceAtLeast(8f),
                    (h.height - pad * 2).coerceAtLeast(8f)
                )
            ) {
                if (h.type == HazardType.LAVA_PIT) {
                    killPlayerInstant()
                } else {
                    damagePlayer(1)
                }
                return
            }
        }
    }

    private fun checkGoal() {
        val b = boss
        if (b != null && b.alive) return // Boss must be defeated to open portal!
        if (abs((playerX + playerW / 2f) - level.goalX) < 36f &&
            abs((playerY + playerH) - level.goalY) < 60f
        ) {
            stageCleared = true
            sound.playVictory()
            val stageClearBonus = (35L + level.stageNumber * 4L) * profile.coinBonusMultiplier()
            val totalCoins = coinsInRun + stageClearBonus.toLong()
            val stars = when {
                deathsInRun == 0L && elapsedMs <= level.parTimeMs -> 3
                deathsInRun <= 2L -> 2
                else -> 1
            }
            val bossGemBonus = if (level.bossType != null) 3L else if (level.stageNumber % 5 == 0) 1L else 0L
            onStageCleared(
                totalCoins,
                gemsInRun + bossGemBonus,
                killsInRun,
                deathsInRun,
                elapsedMs,
                stars
            )
        }
    }

    private fun damagePlayer(amount: Int) {
        if (invulnTimer > 0f || deadTimer > 0f) return
        if (shieldHits > 0) {
            shieldHits--
            invulnTimer = 1.0f
            vy = -300f
            sound.playHit()
            screenShake = 6f
            spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFF00E5FF), 14)
            return
        }
        hearts -= amount
        invulnTimer = 0.9f
        vy = -320f
        sound.playHit()
        screenShake = 8f
        spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFFE63946), 12)
        if (hearts <= 0) {
            killPlayerInstant()
        }
    }

    private fun killPlayerInstant() {
        if (deadTimer > 0f) return
        hearts = 0
        deathsInRun++
        deadTimer = 0.62f
        deathQuip = GameStoryAndLore.deathQuipsAr[rng.nextInt(GameStoryAndLore.deathQuipsAr.size)]
        screenShake = 12f
        sound.playDeath()
        spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFFE63946), 22)
        onDeathTriggered()
    }

    private fun respawnPlayer() {
        playerX = respawnX
        playerY = respawnY
        vx = 0f
        vy = 0f
        hearts = maxHearts
        shieldHits = profile.shieldHitsPerStage()
        invulnTimer = 0.8f
        projectiles.removeAll { !it.fromPlayer }
        for (p in platforms) {
            if (p.base.type == PlatformType.CRUMBLING) {
                p.isVisible = true
                p.crumbleTimer = -1f
            }
        }
    }

    private fun spawnAmbientParticle() {
        val col = when {
            level.biome.hasEmbers -> Color(0xFFFF6B35)
            level.biome.hasWind -> Color(0xFFF4D58D)
            else -> level.biome.accentColor.copy(alpha = 0.65f)
        }
        particles.add(
            PixelParticle(
                x = cameraX + rng.nextFloat() * 540f,
                y = cameraY + rng.nextFloat() * 420f,
                vx = level.windStrength * 0.6f + (rng.nextFloat() - 0.5f) * 30f,
                vy = if (level.biome.hasEmbers) -40f - rng.nextFloat() * 35f else 18f,
                size = 3f + rng.nextFloat() * 3f,
                color = col,
                life = 1.4f,
                maxLife = 1.4f
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            val angle = rng.nextFloat() * 6.283f
            val speed = 60f + rng.nextFloat() * 190f
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 60f,
                    size = 4f + rng.nextFloat() * 4f,
                    color = color,
                    life = 0.45f + rng.nextFloat() * 0.25f,
                    maxLife = 0.7f
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f) it.remove()
        }
    }

    private fun updateAfterImages(dt: Float) {
        val it = afterImages.iterator()
        while (it.hasNext()) {
            val a = it.next()
            a.life -= dt
            if (a.life <= 0f) it.remove()
        }
    }

    private fun rectsOverlap(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    fun snapshot(): GameRenderSnapshot {
        val cooldownTotal = profile.dashCooldownSec()
        val readyRatio = (1f - dashCooldownTimer / cooldownTotal).coerceIn(0f, 1f)
        val banner = if (bossBannerTimer > 0f && level.bossType != null) {
            "${level.bossType.nameAr}: «${level.bossType.introQuoteAr}»"
        } else null

        return GameRenderSnapshot(
            level = level,
            playerX = playerX,
            playerY = playerY,
            playerW = playerW,
            playerH = playerH,
            facingRight = facingRight,
            isGrounded = isGrounded,
            isDashing = dashTimer > 0f,
            isMoving = abs(vx) > 25f,
            spearSwingTimer = spearSwingTimer,
            invulnTimer = invulnTimer,
            hearts = hearts,
            maxHearts = maxHearts,
            shieldHits = shieldHits,
            dashCooldownRatio = readyRatio,
            coinsInRun = coinsInRun,
            gemsInRun = gemsInRun,
            killsInRun = killsInRun,
            deathsInRun = deathsInRun,
            elapsedMs = elapsedMs,
            worldTime = worldTime,
            cameraX = cameraX,
            cameraY = cameraY,
            screenShake = screenShake,
            platforms = platforms.toList(),
            hazards = level.hazards.map { it to hazardPosition(it) },
            hazardPopupActive = isPopupSpikeActive(),
            collectibles = level.collectibles,
            collectedIds = collectedIds.toSet(),
            activeCheckpointId = activeCheckpointId,
            enemies = enemies.map { it.copy() },
            boss = boss?.copy(),
            projectiles = projectiles.map { it.copy() },
            particles = particles.map { it.copy() },
            afterImages = afterImages.map { it.copy() },
            isDeadOverlay = deadTimer > 0f,
            deathQuip = deathQuip,
            isStageClear = stageCleared,
            bossBannerText = banner
        )
    }
}
