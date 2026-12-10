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

enum class EnemyAiState {
    PATROL,
    ALERT,
    CHASE,
    WINDUP,
    ATTACK,
    BLOCK,
    RETREAT
}

data class RuntimePlatform(
    val base: LevelPlatform,
    var x: Float,
    var y: Float,
    var prevX: Float,
    var prevY: Float,
    var crumbleTimer: Float = -1f,
    var brokenRespawnTimer: Float = 0f,
    var isVisible: Boolean = true,
    var disappearCycle: Float = 0f
)

data class RuntimeEnemy(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val patrolLeft: Float,
    val patrolRight: Float,
    val baseY: Float,
    var dir: Float = 1f,
    var vx: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    var shootCooldown: Float = 1.5f,
    var hitFlash: Float = 0f,
    var alive: Boolean = true,
    var phase: Float = 0f,
    var aiState: EnemyAiState = EnemyAiState.PATROL,
    var aiTimer: Float = 0f,
    var isBlocking: Boolean = false,
    var alertFlashTimer: Float = 0f
)

data class RuntimeBoss(
    val type: BossType,
    var x: Float,
    var y: Float,
    val w: Float = 112f,
    val h: Float = 128f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    var facingRight: Boolean = false,
    var actionTimer: Float = 1.6f,
    var patternIndex: Int = 0,
    var hitFlash: Float = 0f,
    var alive: Boolean = true,
    var isWindingUp: Boolean = false
)

data class RuntimeBreakable(
    val base: LevelBreakable,
    var intact: Boolean = true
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

data class HazardRuntime(
    val hazard: LevelHazard,
    val x: Float,
    val y: Float,
    val active: Boolean,
    val angleRad: Float = 0f
)

data class GameRenderSnapshot(
    val level: LevelData,
    val playerX: Float,
    val playerY: Float,
    val playerW: Float,
    val playerH: Float,
    val playerVx: Float,
    val playerVy: Float,
    val facingRight: Boolean,
    val isGrounded: Boolean,
    val isWallSliding: Boolean,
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
    val hazards: List<HazardRuntime>,
    val collectibles: List<LevelCollectible>,
    val collectedIds: Set<Int>,
    val breakables: List<RuntimeBreakable>,
    val nearbyNpc: LevelNpc?,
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
    // True heroic human proportions (Assassin's Creed 2D scale)
    private val playerW = 34f
    private val playerH = 66f

    private var playerX = level.spawnX
    private var playerY = level.spawnY
    private var vx = 0f
    private var vy = 0f
    private var facingRight = true

    private var respawnX = level.spawnX
    private var respawnY = level.spawnY
    private var activeCheckpointId: Int? = null

    private var isGrounded = false
    private var isWallSliding = false
    private var wallDir = 0 // -1 touching wall on left, +1 touching wall on right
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

    private var bossBannerTimer = if (level.bossType != null) 3.6f else 0f

    private val platforms = level.platforms.map {
        RuntimePlatform(base = it, x = it.x, y = it.y, prevX = it.x, prevY = it.y)
    }

    private val breakables = level.breakables.map { RuntimeBreakable(it, intact = true) }

    private val enemies = level.enemies.map {
        RuntimeEnemy(
            id = it.id,
            type = it.type,
            x = it.startX,
            y = it.startY,
            w = it.type.width,
            h = it.type.height,
            patrolLeft = it.patrolLeft,
            patrolRight = it.patrolRight,
            baseY = it.startY,
            hp = it.hp,
            maxHp = it.hp,
            phase = it.id * 0.7f
        )
    }.toMutableList()

    private var boss: RuntimeBoss? = level.bossType?.let { b ->
        RuntimeBoss(
            type = b,
            x = level.worldWidth - 260f,
            y = 550f - 128f,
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

        if (rng.nextFloat() < 0.40f) {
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

        // Closer cinematic 2D action camera (420f tall so characters & buildings fill the viewport!)
        val viewH = 420f
        val viewW = (viewH * viewportAspectRatio.coerceIn(1.3f, 2.5f))
        val targetCamX = (playerX - viewW * 0.34f).coerceIn(0f, (level.worldWidth - viewW).coerceAtLeast(0f))
        val targetCamY = (playerY - viewH * 0.56f).coerceIn(0f, (level.worldHeight - viewH).coerceAtLeast(0f))
        cameraX += (targetCamX - cameraX) * (dt * 9.5f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 7.5f).coerceAtMost(1f)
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
        val maxSpeed = 258f * moveMult

        // Dash activation
        if (input.dashJustPressed && dashCooldownTimer <= 0f && dashTimer <= 0f) {
            val dashLevel = profile.dashMasteryLevel.toInt()
            dashTimer = 0.17f + dashLevel * 0.015f
            dashCooldownTimer = profile.dashCooldownSec()
            invulnTimer = maxOf(invulnTimer, 0.24f + dashLevel * 0.04f)
            vx = (if (facingRight) 1f else -1f) * (600f + dashLevel * 35f)
            vy = 0f
            sound.playDash()
            spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFF00E5FF), 10)
        }

        // Spear melee + projectile throw
        if (input.attackJustPressed && spearCooldownTimer <= 0f) {
            spearCooldownTimer = 0.25f
            spearSwingTimer = 0.22f
            sound.playSpear()
            val dir = if (facingRight) 1f else -1f
            val dmg = profile.spearDamage()

            // Close-range melee sweep hitbox (slices enemies & breaks jars/crates!)
            val meleeX = if (facingRight) playerX + playerW - 6f else playerX - 46f
            val meleeY = playerY + 10f
            val meleeW = 52f
            val meleeH = 44f
            breakJarsInRect(meleeX, meleeY, meleeW, meleeH)
            for (e in enemies) {
                if (e.alive && rectsOverlap(meleeX, meleeY, meleeW, meleeH, e.x, e.y, e.w, e.h)) {
                    hitEnemyFromAttack(e, dmg, attackFromRight = !facingRight)
                }
            }
            val b = boss
            if (b != null && b.alive && rectsOverlap(meleeX, meleeY, meleeW, meleeH, b.x, b.y, b.w, b.h)) {
                damageBoss(b, dmg, meleeX + meleeW / 2f, meleeY + meleeH / 2f)
            }

            // Also fire glowing spear wave projectile
            projectiles.add(
                Projectile(
                    x = if (facingRight) playerX + playerW else playerX - 28f,
                    y = playerY + playerH * 0.38f,
                    vx = dir * (510f + profile.spearPowerLevel * 35f),
                    vy = 0f,
                    w = 28f,
                    h = 10f,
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
            // Dash also smashes clay jars!
            breakJarsInRect(playerX - 4f, playerY, playerW + 8f, playerH)
            if (rng.nextFloat() < 0.7f) {
                afterImages.add(AfterImage(playerX, playerY, facingRight, 0.22f))
            }
        } else {
            val moveDir = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
            if (moveDir != 0f) {
                facingRight = moveDir > 0f
            }

            val standingSlippery = isGrounded && platforms.any {
                it.isVisible && it.base.type == PlatformType.SLIPPERY &&
                    playerX + playerW > it.x && playerX < it.x + it.base.width &&
                    abs((playerY + playerH) - it.y) < 5f
            }
            val accel = if (standingSlippery) 5.5f else if (isGrounded) 19f else 12f
            val targetVx = moveDir * maxSpeed + level.windStrength * (if (isGrounded) 0.20f else 0.68f)
            vx += (targetVx - vx) * (dt * accel).coerceAtMost(1f)

            vy += 1480f * dt
            if (!input.jumpHeld && vy < -220f) {
                vy += 1200f * dt
            }
            if (isWallSliding && vy > 135f) {
                vy = 135f
                if (rng.nextFloat() < 0.35f) {
                    val sparkX = if (wallDir > 0) playerX + playerW else playerX
                    spawnBurst(sparkX, playerY + playerH * 0.5f, level.biome.groundHighlight, 1)
                }
            } else {
                vy = vy.coerceAtMost(800f)
            }
        }

        if (isGrounded) {
            coyoteTimer = 0.12f
            jumpsRemaining = 2
        } else {
            coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
        }

        // Jump execution: Ground/Coyote -> Wall-Jump -> Air Double-Jump!
        if (jumpBufferTimer > 0f) {
            if (coyoteTimer > 0f) {
                vy = -590f
                isGrounded = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
                jumpsRemaining = 1
                sound.playJump()
                spawnBurst(playerX + playerW / 2f, playerY + playerH, Color(0xFFFDF6E3), 7)
            } else if (isWallSliding && wallDir != 0) {
                // Assassin's Creed Wall-Jump!
                vy = -575f
                vx = -wallDir * 310f
                facingRight = wallDir < 0
                isWallSliding = false
                jumpBufferTimer = 0f
                jumpsRemaining = 1
                sound.playJump()
                spawnBurst(
                    if (wallDir > 0) playerX + playerW else playerX,
                    playerY + playerH * 0.5f,
                    Color(0xFFFFC83D),
                    9
                )
            } else if (jumpsRemaining > 0) {
                vy = -540f
                jumpsRemaining--
                jumpBufferTimer = 0f
                sound.playJump()
                spawnBurst(playerX + playerW / 2f, playerY + playerH, Color(0xFF00E5FF), 8)
            }
        }

        // Horizontal movement + wall collision for parkour Wall-Slide!
        val prevLeft = playerX
        val prevRight = playerX + playerW
        playerX += vx * dt
        playerX = playerX.coerceIn(4f, level.worldWidth - playerW - 4f)

        isWallSliding = false
        wallDir = 0
        for (p in platforms) {
            if (!p.isVisible || !p.base.hasWallPillar) continue
            val overlapsY = playerY + playerH > p.y + 12f && playerY < p.y + p.base.height
            if (!overlapsY) continue
            // Hitting left wall of building from left
            if (vx >= 0f && prevRight <= p.x + 8f && playerX + playerW >= p.x) {
                playerX = p.x - playerW
                vx = 0f
                if (!isGrounded && input.right) {
                    isWallSliding = true
                    wallDir = 1
                }
            } else if (vx <= 0f && prevLeft >= p.x + p.base.width - 8f && playerX <= p.x + p.base.width) {
                playerX = p.x + p.base.width
                vx = 0f
                if (!isGrounded && input.left) {
                    isWallSliding = true
                    wallDir = -1
                }
            }
        }

        // Vertical movement + platform landing
        val prevBottom = playerY + playerH
        playerY += vy * dt
        isGrounded = false

        for (p in platforms) {
            if (!p.isVisible) continue
            val overlapsX = playerX + playerW - 4f > p.x && playerX + 4f < p.x + p.base.width
            if (!overlapsX) continue

            if (vy >= 0f && prevBottom <= p.y + 16f && playerY + playerH >= p.y) {
                playerY = p.y - playerH
                isWallSliding = false
                if (p.base.type == PlatformType.BOUNCE_DRUM) {
                    vy = -850f
                    jumpsRemaining = 2
                    isGrounded = false
                    sound.playDrum()
                    screenShake = 5f
                    spawnBurst(playerX + playerW / 2f, p.y, Color(0xFFFFC83D), 12)
                } else {
                    vy = 0f
                    isGrounded = true
                    playerX += (p.x - p.prevX)
                    playerY += (p.y - p.prevY)
                    if (p.base.type == PlatformType.CRUMBLING && p.crumbleTimer < 0f) {
                        p.crumbleTimer = (0.48f - (level.stageNumber / 120f) * 0.14f).coerceAtLeast(0.28f)
                    }
                }
            }
        }

        if (playerY > level.worldHeight + 45f) {
            killPlayerInstant()
        }
    }

    private fun updateEnemies(dt: Float) {
        val playerCx = playerX + playerW / 2f
        val playerCy = playerY + playerH / 2f

        for (e in enemies) {
            if (!e.alive) continue
            e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            e.alertFlashTimer = (e.alertFlashTimer - dt).coerceAtLeast(0f)
            e.phase += dt
            e.shootCooldown = (e.shootCooldown - dt).coerceAtLeast(0f)
            e.aiTimer = (e.aiTimer - dt).coerceAtLeast(0f)

            val enemyCx = e.x + e.w / 2f
            val enemyCy = e.y + e.h / 2f
            val dx = playerCx - enemyCx
            val dy = playerCy - enemyCy
            val distX = abs(dx)
            val sameTier = abs(dy) < 130f

            when (e.type) {
                EnemyType.SCORPION -> {
                    val seesPlayer = sameTier && distX < 230f
                    if (seesPlayer && e.aiState == EnemyAiState.PATROL) {
                        e.aiState = EnemyAiState.CHASE
                        e.alertFlashTimer = 0.7f
                    } else if (!seesPlayer) {
                        e.aiState = EnemyAiState.PATROL
                    }
                    val spd = if (e.aiState == EnemyAiState.CHASE) e.type.speed * 1.65f else e.type.speed
                    if (e.aiState == EnemyAiState.CHASE) {
                        e.dir = if (dx >= 0f) 1f else -1f
                    }
                    movePatrolBounded(e, spd * dt)
                }

                EnemyType.SHIELD_GUARD -> {
                    e.isBlocking = false
                    if (sameTier && distX < 270f) {
                        if (e.aiState == EnemyAiState.PATROL) {
                            e.aiState = EnemyAiState.BLOCK
                            e.alertFlashTimer = 0.7f
                        }
                        when (e.aiState) {
                            EnemyAiState.WINDUP -> {
                                // Telegraph spear lunge!
                                if (e.aiTimer <= 0f) {
                                    e.aiState = EnemyAiState.ATTACK
                                    e.aiTimer = 0.35f
                                    e.vx = e.dir * 270f
                                }
                            }
                            EnemyAiState.ATTACK -> {
                                e.x = (e.x + e.vx * dt).coerceIn(e.patrolLeft, e.patrolRight - e.w)
                                if (e.aiTimer <= 0f) {
                                    e.aiState = EnemyAiState.BLOCK
                                    e.aiTimer = 1.1f
                                }
                            }
                            else -> {
                                e.dir = if (dx >= 0f) 1f else -1f
                                e.isBlocking = true
                                if (distX > 85f) {
                                    movePatrolBounded(e, e.type.speed * 0.75f * dt)
                                }
                                if (distX < 135f && e.shootCooldown <= 0f) {
                                    e.aiState = EnemyAiState.WINDUP
                                    e.aiTimer = 0.42f
                                    e.shootCooldown = 2.0f
                                }
                            }
                        }
                    } else {
                        e.aiState = EnemyAiState.PATROL
                        movePatrolBounded(e, e.type.speed * dt)
                    }
                }

                EnemyType.SHADOW_ASSASSIN -> {
                    if (sameTier && distX < 310f) {
                        if (e.aiState == EnemyAiState.PATROL) {
                            e.aiState = EnemyAiState.CHASE
                            e.alertFlashTimer = 0.8f
                        }
                        when (e.aiState) {
                            EnemyAiState.WINDUP -> {
                                // Crouching before shadow dash slash
                                if (e.aiTimer <= 0f) {
                                    e.aiState = EnemyAiState.ATTACK
                                    e.aiTimer = 0.28f
                                    e.vx = e.dir * 380f
                                    sound.playDash()
                                }
                            }
                            EnemyAiState.ATTACK -> {
                                e.x = (e.x + e.vx * dt).coerceIn(e.patrolLeft, e.patrolRight - e.w)
                                if (rng.nextFloat() < 0.6f) {
                                    spawnBurst(enemyCx, enemyCy, Color(0xFFFF2A5F), 1)
                                }
                                if (e.aiTimer <= 0f) {
                                    e.aiState = EnemyAiState.CHASE
                                    e.shootCooldown = 1.5f
                                }
                            }
                            else -> {
                                e.dir = if (dx >= 0f) 1f else -1f
                                if (distX < 170f && e.shootCooldown <= 0f) {
                                    e.aiState = EnemyAiState.WINDUP
                                    e.aiTimer = 0.36f
                                } else {
                                    movePatrolBounded(e, e.type.speed * dt)
                                }
                            }
                        }
                    } else {
                        e.aiState = EnemyAiState.PATROL
                        movePatrolBounded(e, e.type.speed * 0.6f * dt)
                    }
                }

                EnemyType.SHADOW_ARCHER -> {
                    if (abs(dy) < 220f && distX < 420f) {
                        if (e.aiState == EnemyAiState.PATROL) {
                            e.aiState = EnemyAiState.ALERT
                            e.alertFlashTimer = 0.6f
                        }
                        e.dir = if (dx >= 0f) 1f else -1f
                        // Smart archer: retreats away if player rushes too close!
                        if (distX < 105f) {
                            e.aiState = EnemyAiState.RETREAT
                            val awayDir = -e.dir
                            e.x = (e.x + awayDir * e.type.speed * 1.4f * dt).coerceIn(e.patrolLeft, e.patrolRight - e.w)
                        } else {
                            e.aiState = EnemyAiState.ALERT
                        }

                        if (e.shootCooldown <= 0f) {
                            e.shootCooldown = (1.9f - (level.stageNumber / 120f) * 0.75f).coerceAtLeast(1.0f)
                            val aimVy = (dy * 0.55f).coerceIn(-120f, 120f)
                            projectiles.add(
                                Projectile(
                                    x = e.x + if (e.dir > 0) e.w else -14f,
                                    y = e.y + 18f,
                                    vx = e.dir * 295f,
                                    vy = aimVy,
                                    w = 16f,
                                    h = 6f,
                                    fromPlayer = false,
                                    damage = 1,
                                    color = Color(0xFFFF2A5F),
                                    life = 2.0f
                                )
                            )
                        }
                    } else {
                        e.aiState = EnemyAiState.PATROL
                        movePatrolBounded(e, e.type.speed * 0.55f * dt)
                    }
                }

                EnemyType.FIRE_IMP -> {
                    val seesPlayer = distX < 300f && abs(dy) < 220f
                    if (seesPlayer) {
                        if (e.aiState == EnemyAiState.PATROL) {
                            e.aiState = EnemyAiState.CHASE
                            e.alertFlashTimer = 0.6f
                        }
                        e.dir = if (dx >= 0f) 1f else -1f
                        // Swoop toward player height
                        val targetY = (playerY - 12f).coerceIn(e.baseY - 40f, e.baseY + 75f)
                        e.y += (targetY - e.y) * (dt * 2.8f)
                        e.x = (e.x + e.dir * e.type.speed * 1.15f * dt).coerceIn(e.patrolLeft, e.patrolRight - e.w)
                    } else {
                        e.aiState = EnemyAiState.PATROL
                        e.y += sin(e.phase * 4.5f) * 44f * dt
                        movePatrolBounded(e, e.type.speed * 0.85f * dt)
                    }
                }

                EnemyType.STONE_SENTINEL -> {
                    if (sameTier && distX < 250f) {
                        if (e.aiState == EnemyAiState.PATROL) {
                            e.aiState = EnemyAiState.CHASE
                            e.alertFlashTimer = 0.7f
                        }
                        when (e.aiState) {
                            EnemyAiState.WINDUP -> {
                                if (e.aiTimer <= 0f) {
                                    e.aiState = EnemyAiState.ATTACK
                                    e.aiTimer = 0.4f
                                    screenShake = 6f
                                    sound.playBossRoar()
                                    spawnBurst(enemyCx, e.y + e.h, Color(0xFFFFC83D), 12)
                                    projectiles.add(
                                        Projectile(e.x, e.y + e.h - 16f, -210f, 0f, 16f, 14f, false, 1, Color(0xFF00E5FF), 1.3f)
                                    )
                                    projectiles.add(
                                        Projectile(e.x + e.w, e.y + e.h - 16f, 210f, 0f, 16f, 14f, false, 1, Color(0xFF00E5FF), 1.3f)
                                    )
                                }
                            }
                            EnemyAiState.ATTACK -> {
                                if (e.aiTimer <= 0f) {
                                    e.aiState = EnemyAiState.CHASE
                                    e.shootCooldown = 2.4f
                                }
                            }
                            else -> {
                                e.dir = if (dx >= 0f) 1f else -1f
                                if (distX < 140f && e.shootCooldown <= 0f) {
                                    e.aiState = EnemyAiState.WINDUP
                                    e.aiTimer = 0.55f
                                } else {
                                    movePatrolBounded(e, e.type.speed * dt)
                                }
                            }
                        }
                    } else {
                        e.aiState = EnemyAiState.PATROL
                        movePatrolBounded(e, e.type.speed * dt)
                    }
                }
            }

            // Player vs Enemy body collision (stomp from above works on unarmored heads!)
            if (rectsOverlap(playerX, playerY, playerW, playerH, e.x + 4f, e.y + 4f, e.w - 8f, e.h - 6f)) {
                if (vy > 80f && playerY + playerH < e.y + e.h * 0.45f && e.type != EnemyType.STONE_SENTINEL) {
                    vy = -480f
                    damageEnemyDirect(e, profile.spearDamage() + 1)
                } else {
                    damagePlayer(1)
                }
            }
        }
    }

    private fun movePatrolBounded(e: RuntimeEnemy, stepDist: Float) {
        e.x += e.dir * stepDist
        if (e.x <= e.patrolLeft) {
            e.x = e.patrolLeft
            e.dir = 1f
        } else if (e.x + e.w >= e.patrolRight) {
            e.x = e.patrolRight - e.w
            e.dir = -1f
        }
    }

    private fun updateBoss(dt: Float) {
        val b = boss ?: return
        if (!b.alive) return
        b.hitFlash = (b.hitFlash - dt).coerceAtLeast(0f)

        val enraged = b.hp <= b.maxHp / 2
        val speedScale = if (enraged) 1.40f else 1.0f
        b.facingRight = playerX > b.x + b.w / 2f

        b.actionTimer -= dt
        b.isWindingUp = b.actionTimer in 0.01f..0.42f
        if (b.actionTimer <= 0f) {
            b.patternIndex = (b.patternIndex + 1) % 3
            b.actionTimer = if (enraged) 1.45f else 2.1f
            sound.playBossRoar()
            when (b.patternIndex) {
                0 -> {
                    b.vx = (if (b.facingRight) 1f else -1f) * (310f + b.type.stageNumber * 1.1f) * speedScale
                    b.vy = -240f
                }
                1 -> {
                    val shots = if (enraged) 5 else 3
                    val dir = if (b.facingRight) 1f else -1f
                    for (i in 0 until shots) {
                        val spreadY = (i - shots / 2) * 80f
                        projectiles.add(
                            Projectile(
                                x = b.x + b.w / 2f,
                                y = b.y + b.h * 0.45f,
                                vx = dir * (295f * speedScale),
                                vy = spreadY,
                                w = 18f,
                                h = 18f,
                                fromPlayer = false,
                                damage = 1,
                                color = b.type.glowColor,
                                life = 2.6f
                            )
                        )
                    }
                }
                2 -> {
                    b.vy = -600f
                    b.vx = (if (b.facingRight) 1f else -1f) * 165f
                }
            }
        }

        b.vy += 1220f * dt
        b.x += b.vx * dt
        b.y += b.vy * dt
        b.vx *= (1f - dt * 1.4f).coerceAtLeast(0.5f)

        b.x = b.x.coerceIn(24f, level.worldWidth - b.w - 24f)
        val arenaFloorY = 550f
        if (b.y + b.h >= arenaFloorY) {
            if (b.vy > 360f) {
                screenShake = 9f
                spawnBurst(b.x + b.w / 2f, arenaFloorY, b.type.glowColor, 16)
                projectiles.add(
                    Projectile(b.x, arenaFloorY - 20f, -275f * speedScale, 0f, 20f, 20f, false, 1, b.type.glowColor, 1.9f)
                )
                projectiles.add(
                    Projectile(b.x + b.w, arenaFloorY - 20f, 275f * speedScale, 0f, 20f, 20f, false, 1, b.type.glowColor, 1.9f)
                )
            }
            b.y = arenaFloorY - b.h
            b.vy = 0f
        }

        if (rectsOverlap(playerX, playerY, playerW, playerH, b.x + 10f, b.y + 10f, b.w - 20f, b.h - 14f)) {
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
                if (breakJarsInRect(pr.x, pr.y, pr.w, pr.h)) {
                    iterator.remove()
                    continue
                }
                var hit = false
                for (e in enemies) {
                    if (e.alive && rectsOverlap(pr.x, pr.y, pr.w, pr.h, e.x, e.y, e.w, e.h)) {
                        val hitFromRight = pr.vx < 0f
                        hitEnemyFromAttack(e, pr.damage, hitFromRight)
                        hit = true
                        break
                    }
                }
                val b = boss
                if (!hit && b != null && b.alive && rectsOverlap(pr.x, pr.y, pr.w, pr.h, b.x, b.y, b.w, b.h)) {
                    damageBoss(b, pr.damage, pr.x, pr.y)
                    hit = true
                }
                if (hit) iterator.remove()
            } else {
                if (rectsOverlap(pr.x, pr.y, pr.w, pr.h, playerX + 5f, playerY + 6f, playerW - 10f, playerH - 10f)) {
                    damagePlayer(pr.damage)
                    iterator.remove()
                }
            }
        }
    }

    private fun breakJarsInRect(rx: Float, ry: Float, rw: Float, rh: Float): Boolean {
        var brokeAny = false
        for (br in breakables) {
            if (!br.intact) continue
            val jx = br.base.x - 16f
            val jy = br.base.y - 34f
            if (rectsOverlap(rx, ry, rw, rh, jx, jy, 32f, 34f)) {
                br.intact = false
                brokeAny = true
                sound.playJarBreak()
                spawnBurst(br.base.x, br.base.y - 16f, Color(0xFFD4A373), 12)
                coinsInRun += (25L * profile.coinBonusMultiplier()).toLong()
                if (hearts < maxHearts) {
                    hearts = (hearts + 1).coerceAtMost(maxHearts)
                    spawnBurst(br.base.x, br.base.y - 24f, Color(0xFFE63946), 8)
                }
            }
        }
        return brokeAny
    }

    private fun hitEnemyFromAttack(e: RuntimeEnemy, dmg: Int, attackFromRight: Boolean) {
        // Shield Guard blocks attacks hitting its shielded front!
        val hittingFront = (e.dir > 0f && attackFromRight) || (e.dir < 0f && !attackFromRight)
        if (e.isBlocking && hittingFront) {
            sound.playClang()
            spawnBurst(e.x + e.w / 2f, e.y + e.h * 0.45f, Color(0xFFFFD166), 8)
            return
        }
        damageEnemyDirect(e, dmg)
    }

    private fun damageEnemyDirect(e: RuntimeEnemy, dmg: Int) {
        e.hp -= dmg
        e.hitFlash = 0.16f
        sound.playHit()
        spawnBurst(e.x + e.w / 2f, e.y + e.h / 2f, Color(0xFFFFC83D), 8)
        if (e.hp <= 0) {
            e.alive = false
            killsInRun++
            coinsInRun += (20L * profile.coinBonusMultiplier()).toLong()
            spawnBurst(e.x + e.w / 2f, e.y + e.h / 2f, Color(0xFFE63946), 16)
        }
    }

    private fun damageBoss(b: RuntimeBoss, dmg: Int, hitX: Float, hitY: Float) {
        b.hp -= dmg
        b.hitFlash = 0.14f
        sound.playHit()
        screenShake = 4.5f
        spawnBurst(hitX, hitY, Color(0xFFFFC83D), 9)
        if (b.hp <= 0) {
            b.alive = false
            killsInRun++
            gemsInRun += 5L
            coinsInRun += (140L * profile.coinBonusMultiplier()).toLong()
            sound.playVictory()
            screenShake = 15f
            spawnBurst(b.x + b.w / 2f, b.y + b.h / 2f, b.type.glowColor, 36)
        }
    }

    private fun checkCollectiblesAndCheckpoints() {
        val magnetRadius = 32f + profile.amuletLuckLevel * 18f
        for (c in level.collectibles) {
            if (c.id in collectedIds) continue
            val dx = (playerX + playerW / 2f) - c.x
            val dy = (playerY + playerH / 2f) - c.y
            if (dx * dx + dy * dy <= magnetRadius * magnetRadius) {
                collectedIds.add(c.id)
                when (c.type) {
                    CollectibleType.COIN -> {
                        coinsInRun += (12L * profile.coinBonusMultiplier()).toLong()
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
                abs((playerX + playerW / 2f) - cp.x) < 42f &&
                abs((playerY + playerH) - cp.y) < 60f
            ) {
                activeCheckpointId = cp.id
                respawnX = cp.x - playerW / 2f
                respawnY = cp.y - playerH - 2f
                sound.playCheckpoint()
                spawnBurst(cp.x, cp.y - 32f, Color(0xFFFFC83D), 16)
            }
        }
    }

    private fun evaluateHazard(h: LevelHazard): HazardRuntime {
        return when (h.type) {
            HazardType.POPUP_SPIKE -> {
                val active = ((worldTime + h.phase) % 2.6f) < 1.35f
                HazardRuntime(h, h.x, h.y, active)
            }
            HazardType.TOXIC_GAS -> {
                // Erupts rhythmically! Warning mist precedes active cloud
                val cycle = (worldTime + h.phase) % 3.4f
                val active = cycle in 1.15f..2.75f
                if (active && rng.nextFloat() < 0.25f) {
                    particles.add(
                        PixelParticle(
                            x = h.x + rng.nextFloat() * h.width,
                            y = h.y + h.height - rng.nextFloat() * 14f,
                            vx = (rng.nextFloat() - 0.5f) * 26f,
                            vy = -48f - rng.nextFloat() * 38f,
                            size = 5f + rng.nextFloat() * 5f,
                            color = level.biome.gasColor.copy(alpha = 0.82f),
                            life = 0.7f,
                            maxLife = 0.7f
                        )
                    )
                }
                HazardRuntime(h, h.x, h.y, active)
            }
            HazardType.PENDULUM_AXE -> {
                val angle = sin(worldTime * h.speed + h.phase) * 1.12f
                val bladeX = h.x + sin(angle) * h.height - 18f
                val bladeY = h.y + cos(angle) * h.height - 18f
                HazardRuntime(h, bladeX, bladeY, true, angle)
            }
            else -> {
                val s = sin(worldTime * h.speed + h.phase) * 0.5f + 0.5f
                HazardRuntime(h, h.x + s * h.moveDx, h.y + s * h.moveDy, true)
            }
        }
    }

    private fun checkHazards() {
        for (h in level.hazards) {
            val rt = evaluateHazard(h)
            if (!rt.active) continue

            val checkW = if (h.type == HazardType.PENDULUM_AXE) 36f else h.width
            val checkH = if (h.type == HazardType.PENDULUM_AXE) 36f else h.height
            val pad = when (h.type) {
                HazardType.LAVA_PIT -> 0f
                HazardType.TOXIC_GAS -> 10f
                else -> 6f
            }

            if (rectsOverlap(
                    playerX + 6f,
                    playerY + 6f,
                    playerW - 12f,
                    playerH - 8f,
                    rt.x + pad,
                    rt.y + pad,
                    (checkW - pad * 2).coerceAtLeast(10f),
                    (checkH - pad * 2).coerceAtLeast(10f)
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
        if (b != null && b.alive) return
        if (abs((playerX + playerW / 2f) - level.goalX) < 42f &&
            abs((playerY + playerH) - level.goalY) < 68f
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
            vy = -310f
            sound.playClang()
            screenShake = 6f
            spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFF00E5FF), 14)
            return
        }
        hearts -= amount
        invulnTimer = 0.95f
        vy = -330f
        sound.playHit()
        screenShake = 8f
        spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFFE63946), 14)
        if (hearts <= 0) {
            killPlayerInstant()
        }
    }

    private fun killPlayerInstant() {
        if (deadTimer > 0f) return
        hearts = 0
        deathsInRun++
        deadTimer = 0.64f
        deathQuip = GameStoryAndLore.deathQuipsAr[rng.nextInt(GameStoryAndLore.deathQuipsAr.size)]
        screenShake = 12f
        sound.playDeath()
        spawnBurst(playerX + playerW / 2f, playerY + playerH / 2f, Color(0xFFE63946), 24)
        onDeathTriggered()
    }

    private fun respawnPlayer() {
        playerX = respawnX
        playerY = respawnY
        vx = 0f
        vy = 0f
        hearts = maxHearts
        shieldHits = profile.shieldHitsPerStage()
        invulnTimer = 0.85f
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
            level.biome.hasToxicGas -> level.biome.gasColor.copy(alpha = 0.55f)
            level.biome.hasWind -> Color(0xFFF4D58D)
            else -> level.biome.accentColor.copy(alpha = 0.65f)
        }
        particles.add(
            PixelParticle(
                x = cameraX + rng.nextFloat() * 720f,
                y = cameraY + rng.nextFloat() * 400f,
                vx = level.windStrength * 0.6f + (rng.nextFloat() - 0.5f) * 30f,
                vy = if (level.biome.hasEmbers || level.biome.hasToxicGas) -32f - rng.nextFloat() * 30f else 18f,
                size = 3f + rng.nextFloat() * 3.5f,
                color = col,
                life = 1.4f,
                maxLife = 1.4f
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            val angle = rng.nextFloat() * 6.283f
            val speed = 60f + rng.nextFloat() * 195f
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 60f,
                    size = 4f + rng.nextFloat() * 4.5f,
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

        val nearbyNpc = level.npcs.firstOrNull { npc ->
            abs((playerX + playerW / 2f) - npc.x) < 72f && abs((playerY + playerH) - npc.y) < 75f
        }

        return GameRenderSnapshot(
            level = level,
            playerX = playerX,
            playerY = playerY,
            playerW = playerW,
            playerH = playerH,
            playerVx = vx,
            playerVy = vy,
            facingRight = facingRight,
            isGrounded = isGrounded,
            isWallSliding = isWallSliding,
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
            hazards = level.hazards.map { evaluateHazard(it) },
            collectibles = level.collectibles,
            collectedIds = collectedIds.toSet(),
            breakables = breakables.map { it.copy() },
            nearbyNpc = nearbyNpc,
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
