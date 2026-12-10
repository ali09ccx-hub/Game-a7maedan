package com.example.game

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object LevelGenerator {

    private const val WORLD_HEIGHT = 760f
    private const val BASE_GROUND_Y = 540f

    fun generateStage(stageNumber: Int): LevelData {
        val clampedStage = stageNumber.coerceIn(1, 120)
        val biome = BiomeId.forStage(clampedStage)
        val boss = BossType.forStage(clampedStage)

        if (boss != null) {
            return generateBossArena(clampedStage, biome, boss)
        }

        val rng = Random(clampedStage * 7919L + 1337L)
        val difficulty = (clampedStage - 1) / 119f // 0.0 -> 1.0
        val segmentCount = 8 + (clampedStage / 10).coerceAtMost(10)

        val platforms = mutableListOf<LevelPlatform>()
        val hazards = mutableListOf<LevelHazard>()
        val collectibles = mutableListOf<LevelCollectible>()
        val checkpoints = mutableListOf<LevelCheckpoint>()
        val enemies = mutableListOf<LevelEnemy>()

        var platId = 1
        var hazId = 1
        var colId = 1
        var cpId = 1
        var enemyId = 1

        // Starting safe platform
        platforms.add(
            LevelPlatform(
                id = platId++,
                x = 20f,
                y = BASE_GROUND_Y,
                width = 240f,
                height = 140f,
                type = PlatformType.SOLID
            )
        )
        // Welcome coins
        collectibles.add(LevelCollectible(colId++, 160f, BASE_GROUND_Y - 36f, CollectibleType.COIN))
        collectibles.add(LevelCollectible(colId++, 200f, BASE_GROUND_Y - 36f, CollectibleType.COIN))

        var curX = 260f
        var curY = BASE_GROUND_Y

        val midCheckpointSeg = segmentCount / 2
        val lateCheckpointSeg = if (segmentCount >= 13) (segmentCount * 3) / 4 else -1

        for (seg in 0 until segmentCount) {
            val isCheckpointSeg = (seg == midCheckpointSeg || seg == lateCheckpointSeg)

            // Fair reachable horizontal gap & vertical delta
            val minGap = 62f + difficulty * 48f
            val maxGap = 115f + difficulty * 85f
            val gap = rng.nextFloat() * (maxGap - minGap) + minGap

            val deltaY = if (isCheckpointSeg) {
                rng.nextInt(-30, 30).toFloat()
            } else {
                rng.nextInt(-88, 78).toFloat()
            }
            val nextY = (curY + deltaY).coerceIn(250f, 595f)
            val nextX = curX + gap

            // Choose platform type based on difficulty & biome
            val pType = when {
                isCheckpointSeg -> PlatformType.SOLID
                seg == 0 -> if (biome.isSlippery) PlatformType.SLIPPERY else PlatformType.SOLID
                else -> {
                    val roll = rng.nextFloat()
                    when {
                        clampedStage >= 5 && roll < 0.16f + difficulty * 0.16f -> PlatformType.CRUMBLING
                        clampedStage >= 8 && roll < 0.30f + difficulty * 0.16f -> PlatformType.MOVING
                        clampedStage >= 4 && roll < 0.42f -> PlatformType.BOUNCE_DRUM
                        clampedStage >= 25 && roll < 0.56f && biome.isSlippery -> PlatformType.SLIPPERY
                        clampedStage >= 55 && roll < 0.66f -> PlatformType.DISAPPEARING
                        else -> PlatformType.SOLID
                    }
                }
            }

            val width = when {
                isCheckpointSeg -> 210f
                pType == PlatformType.BOUNCE_DRUM -> 92f
                pType == PlatformType.CRUMBLING -> (135f - difficulty * 45f).coerceAtLeast(80f)
                pType == PlatformType.DISAPPEARING -> (125f - difficulty * 35f).coerceAtLeast(82f)
                pType == PlatformType.MOVING -> (140f - difficulty * 38f).coerceAtLeast(88f)
                else -> rng.nextInt(170, 290).toFloat() - difficulty * 45f
            }.coerceAtLeast(80f)

            val moveDx = if (pType == PlatformType.MOVING && rng.nextBoolean()) (65f + difficulty * 55f) else 0f
            val moveDy = if (pType == PlatformType.MOVING && moveDx == 0f) (55f + difficulty * 50f) else 0f

            platforms.add(
                LevelPlatform(
                    id = platId++,
                    x = nextX,
                    y = nextY,
                    width = width,
                    height = if (pType == PlatformType.SOLID || pType == PlatformType.SLIPPERY) 130f else 26f,
                    type = pType,
                    moveDx = moveDx,
                    moveDy = moveDy,
                    moveSpeed = 1.2f + difficulty * 1.1f,
                    phaseOffset = seg * 0.8f
                )
            )

            // Bounce drum gives an upper bonus / high jump platform next
            if (pType == PlatformType.BOUNCE_DRUM) {
                collectibles.add(LevelCollectible(colId++, nextX + width / 2f, nextY - 95f, CollectibleType.COIN))
                collectibles.add(LevelCollectible(colId++, nextX + width / 2f, nextY - 145f, CollectibleType.COIN))
            }

            // Checkpoint brazier
            if (isCheckpointSeg) {
                checkpoints.add(LevelCheckpoint(cpId++, nextX + width * 0.45f, nextY))
                if (clampedStage >= 12) {
                    collectibles.add(LevelCollectible(colId++, nextX + width * 0.72f, nextY - 38f, CollectibleType.HEART))
                }
            } else {
                // Coins above platform
                val coinCount = rng.nextInt(1, 4)
                for (c in 0 until coinCount) {
                    val cx = nextX + 24f + c * 32f
                    if (cx < nextX + width - 16f) {
                        collectibles.add(LevelCollectible(colId++, cx, nextY - 36f - (c % 2) * 16f, CollectibleType.COIN))
                    }
                }
                // Rare Nile Gem on risky segments
                if (seg == segmentCount - 2 || (seg == 3 && clampedStage % 3 == 0)) {
                    collectibles.add(LevelCollectible(colId++, nextX + width / 2f, nextY - 85f, CollectibleType.GEM))
                }
            }

            // Hazards on solid/slippery wide platforms
            if (!isCheckpointSeg && (pType == PlatformType.SOLID || pType == PlatformType.SLIPPERY) && width >= 150f) {
                val hRoll = rng.nextFloat()
                if (hRoll < 0.45f + difficulty * 0.35f) {
                    val spikeW = if (width >= 220f && rng.nextFloat() < 0.4f + difficulty * 0.3f) 56f else 32f
                    val spikeX = nextX + width * 0.42f
                    val hType = if (clampedStage >= 14 && rng.nextFloat() < 0.32f) {
                        HazardType.POPUP_SPIKE
                    } else {
                        HazardType.SPIKE_UP
                    }
                    hazards.add(
                        LevelHazard(
                            id = hazId++,
                            x = spikeX,
                            y = nextY - 22f,
                            width = spikeW,
                            height = 22f,
                            type = hType,
                            phase = seg * 0.9f
                        )
                    )
                }
            }

            // Spinning Sawblades over gaps or sweeping platforms
            if (!isCheckpointSeg && clampedStage >= 3 && rng.nextFloat() < 0.25f + difficulty * 0.42f) {
                val sawHorizontal = rng.nextBoolean()
                hazards.add(
                    LevelHazard(
                        id = hazId++,
                        x = if (sawHorizontal) nextX + width * 0.25f else nextX - gap * 0.45f,
                        y = nextY - 58f,
                        width = 34f,
                        height = 34f,
                        type = HazardType.SAW_BLADE,
                        moveDx = if (sawHorizontal) min(90f, width * 0.45f) else 0f,
                        moveDy = if (!sawHorizontal) 68f + difficulty * 30f else 0f,
                        speed = 1.6f + difficulty * 1.9f,
                        phase = seg * 1.1f
                    )
                )
            }

            // Enemies
            if (!isCheckpointSeg && (pType == PlatformType.SOLID || pType == PlatformType.SLIPPERY) && width >= 155f) {
                val spawnEnemy = rng.nextFloat() < (0.34f + difficulty * 0.45f)
                if (spawnEnemy) {
                    val eType = when {
                        clampedStage < 6 -> EnemyType.SCORPION
                        clampedStage < 18 -> if (rng.nextBoolean()) EnemyType.SCORPION else EnemyType.SHADOW_ARCHER
                        clampedStage < 40 -> listOf(EnemyType.SCORPION, EnemyType.SHADOW_ARCHER, EnemyType.FIRE_IMP)[rng.nextInt(3)]
                        else -> EnemyType.entries[rng.nextInt(EnemyType.entries.size)]
                    }
                    val scaledHp = eType.baseHp + (clampedStage / 35)
                    enemies.add(
                        LevelEnemy(
                            id = enemyId++,
                            type = eType,
                            startX = nextX + width * 0.6f,
                            startY = if (eType == EnemyType.FIRE_IMP) nextY - 78f else nextY - 34f,
                            patrolLeft = nextX + 14f,
                            patrolRight = nextX + width - 14f,
                            hp = scaledHp
                        )
                    )
                }
            }

            curX = nextX + width + moveDx
            curY = nextY
        }

        // Final Victory Portal Platform
        val goalPlatX = curX + 85f
        val goalPlatY = (curY - 10f).coerceIn(270f, 540f)
        platforms.add(
            LevelPlatform(
                id = platId++,
                x = goalPlatX,
                y = goalPlatY,
                width = 240f,
                height = 150f,
                type = PlatformType.SOLID
            )
        )

        val worldWidth = goalPlatX + 320f
        // Bottom magma/spike pit hazard line visual + death floor
        hazards.add(
            LevelHazard(
                id = hazId++,
                x = 0f,
                y = WORLD_HEIGHT - 28f,
                width = worldWidth,
                height = 28f,
                type = HazardType.LAVA_PIT
            )
        )

        val wind = if (biome.hasWind) {
            val dir = if (clampedStage % 2 == 0) -1f else 1f
            dir * (48f + difficulty * 75f)
        } else {
            0f
        }

        return LevelData(
            stageNumber = clampedStage,
            titleAr = GameStoryAndLore.stageTitleAr(clampedStage),
            biome = biome,
            worldWidth = worldWidth,
            worldHeight = WORLD_HEIGHT,
            spawnX = 80f,
            spawnY = BASE_GROUND_Y - 48f,
            goalX = goalPlatX + 140f,
            goalY = goalPlatY,
            platforms = platforms,
            hazards = hazards,
            collectibles = collectibles,
            checkpoints = checkpoints,
            enemies = enemies,
            bossType = null,
            windStrength = wind,
            parTimeMs = (24000L + segmentCount * 3200L)
        )
    }

    private fun generateBossArena(stageNumber: Int, biome: BiomeId, boss: BossType): LevelData {
        val arenaWidth = 1040f
        val floorY = 560f
        val platforms = listOf(
            // Main arena floor
            LevelPlatform(1, 20f, floorY, arenaWidth - 40f, 160f, PlatformType.SOLID),
            // Left & Right elevated tactical ledges
            LevelPlatform(2, 90f, 425f, 160f, 24f, PlatformType.SOLID),
            LevelPlatform(3, arenaWidth - 250f, 425f, 160f, 24f, PlatformType.SOLID),
            // Center high perch
            LevelPlatform(4, arenaWidth / 2f - 95f, 325f, 190f, 24f, PlatformType.SOLID),
            // Two Daluka bounce drums for fast evasion!
            LevelPlatform(5, 290f, floorY - 10f, 74f, 24f, PlatformType.BOUNCE_DRUM),
            LevelPlatform(6, arenaWidth - 364f, floorY - 10f, 74f, 24f, PlatformType.BOUNCE_DRUM)
        )

        val hazards = mutableListOf(
            LevelHazard(1, 0f, WORLD_HEIGHT - 24f, arenaWidth, 24f, HazardType.LAVA_PIT)
        )
        if (stageNumber >= 60) {
            hazards.add(
                LevelHazard(
                    id = 2,
                    x = arenaWidth / 2f - 28f,
                    y = 220f,
                    width = 34f,
                    height = 34f,
                    type = HazardType.SAW_BLADE,
                    moveDx = 190f,
                    speed = 1.6f + (stageNumber / 60f)
                )
            )
        }

        val collectibles = listOf(
            LevelCollectible(1, 170f, 385f, CollectibleType.HEART),
            LevelCollectible(2, arenaWidth - 170f, 385f, CollectibleType.HEART),
            LevelCollectible(3, arenaWidth / 2f, 280f, CollectibleType.GEM),
            LevelCollectible(4, arenaWidth / 2f - 45f, 285f, CollectibleType.COIN),
            LevelCollectible(5, arenaWidth / 2f + 45f, 285f, CollectibleType.COIN)
        )

        return LevelData(
            stageNumber = stageNumber,
            titleAr = "مواجهة الزعيم: ${boss.nameAr}",
            biome = biome,
            worldWidth = arenaWidth,
            worldHeight = WORLD_HEIGHT,
            spawnX = 110f,
            spawnY = floorY - 50f,
            goalX = arenaWidth - 95f, // Opens after boss defeat
            goalY = floorY,
            platforms = platforms,
            hazards = hazards,
            collectibles = collectibles,
            checkpoints = emptyList(),
            enemies = emptyList(),
            bossType = boss,
            windStrength = 0f,
            parTimeMs = 65000L
        )
    }
}
