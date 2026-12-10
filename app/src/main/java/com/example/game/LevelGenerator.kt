package com.example.game

import kotlin.math.min
import kotlin.random.Random

object LevelGenerator {

    private const val WORLD_HEIGHT = 760f
    private const val BASE_GROUND_Y = 530f

    fun generateStage(stageNumber: Int): LevelData {
        val clampedStage = stageNumber.coerceIn(1, 120)
        val biome = BiomeId.forStage(clampedStage)
        val boss = BossType.forStage(clampedStage)

        if (boss != null) {
            return generateBossArena(clampedStage, biome, boss)
        }

        val rng = Random(clampedStage * 7919L + 1337L)
        val difficulty = (clampedStage - 1) / 119f
        val segmentCount = 9 + (clampedStage / 12).coerceAtMost(9)

        val platforms = mutableListOf<LevelPlatform>()
        val hazards = mutableListOf<LevelHazard>()
        val collectibles = mutableListOf<LevelCollectible>()
        val checkpoints = mutableListOf<LevelCheckpoint>()
        val enemies = mutableListOf<LevelEnemy>()
        val breakables = mutableListOf<LevelBreakable>()
        val npcs = mutableListOf<LevelNpc>()
        val props = mutableListOf<LevelProp>()

        var platId = 1
        var hazId = 1
        var colId = 1
        var cpId = 1
        var enemyId = 1
        var breakId = 1
        var npcId = 1
        var propId = 1

        // Starting Courtyard / City Gate Platform
        platforms.add(
            LevelPlatform(
                id = platId++,
                x = 16f,
                y = BASE_GROUND_Y,
                width = 320f,
                height = 240f,
                type = PlatformType.SOLID,
                hasWallPillar = true
            )
        )
        props.add(LevelProp(propId++, 76f, BASE_GROUND_Y, PropType.PALACE_ARCH, 1.1f))
        props.add(LevelProp(propId++, 165f, BASE_GROUND_Y, PropType.TORCH_BRAZIER, 1f))
        props.add(LevelProp(propId++, 280f, BASE_GROUND_Y, PropType.PALM_TREE, 1.05f))

        // Starting friendly Commander / Scout on key stages or every 3 stages
        if (clampedStage == 1 || clampedStage % 3 == 0) {
            val quote = GameStoryAndLore.npcScoutQuotesAr[(clampedStage + rng.nextInt(3)) % GameStoryAndLore.npcScoutQuotesAr.size]
            val isQueen = clampedStage % 6 == 0
            npcs.add(
                LevelNpc(
                    id = npcId++,
                    x = 225f,
                    y = BASE_GROUND_Y,
                    portraitId = if (isQueen) SpeakerPortraitId.QUEEN_AMANIRENAS else if (clampedStage % 2 == 1) SpeakerPortraitId.COMMANDER_PIYE else SpeakerPortraitId.SCOUT_OSMAN,
                    nameAr = if (isQueen) "الكنداكا أماني" else if (clampedStage % 2 == 1) "القائد بعانخي" else "الكشّاف عثمان",
                    titleAr = if (isQueen) "حامية النيل" else "حرس كوش",
                    quoteAr = quote
                )
            )
        }

        // Breakable jar near start
        breakables.add(LevelBreakable(breakId++, 295f, BASE_GROUND_Y, BreakableType.CLAY_JAR))
        collectibles.add(LevelCollectible(colId++, 185f, BASE_GROUND_Y - 46f, CollectibleType.COIN))

        var curX = 336f
        var curY = BASE_GROUND_Y

        val midCheckpointSeg = segmentCount / 2
        val lateCheckpointSeg = if (segmentCount >= 13) (segmentCount * 3) / 4 else -1

        for (seg in 0 until segmentCount) {
            val isCheckpointSeg = (seg == midCheckpointSeg || seg == lateCheckpointSeg)

            val minGap = 58f + difficulty * 46f
            val maxGap = 112f + difficulty * 76f
            val gap = rng.nextFloat() * (maxGap - minGap) + minGap

            val deltaY = if (isCheckpointSeg) {
                rng.nextInt(-25, 25).toFloat()
            } else {
                rng.nextInt(-85, 72).toFloat()
            }
            val nextY = (curY + deltaY).coerceIn(250f, 575f)
            val nextX = curX + gap

            val pType = when {
                isCheckpointSeg -> PlatformType.SOLID
                seg == 0 -> if (biome.isSlippery) PlatformType.SLIPPERY else PlatformType.SOLID
                else -> {
                    val roll = rng.nextFloat()
                    when {
                        clampedStage >= 5 && roll < 0.16f + difficulty * 0.14f -> PlatformType.CRUMBLING
                        clampedStage >= 7 && roll < 0.30f + difficulty * 0.14f -> PlatformType.MOVING
                        clampedStage >= 3 && roll < 0.42f -> PlatformType.BOUNCE_DRUM
                        clampedStage >= 21 && roll < 0.54f && biome.isSlippery -> PlatformType.SLIPPERY
                        clampedStage >= 45 && roll < 0.63f -> PlatformType.DISAPPEARING
                        else -> PlatformType.SOLID
                    }
                }
            }

            val width = when {
                isCheckpointSeg -> 260f
                pType == PlatformType.BOUNCE_DRUM -> 96f
                pType == PlatformType.CRUMBLING -> (145f - difficulty * 40f).coerceAtLeast(90f)
                pType == PlatformType.DISAPPEARING -> (135f - difficulty * 32f).coerceAtLeast(90f)
                pType == PlatformType.MOVING -> (150f - difficulty * 34f).coerceAtLeast(96f)
                else -> rng.nextInt(210, 340).toFloat() - difficulty * 40f
            }.coerceAtLeast(90f)

            val moveDx = if (pType == PlatformType.MOVING && rng.nextBoolean()) (65f + difficulty * 55f) else 0f
            val moveDy = if (pType == PlatformType.MOVING && moveDx == 0f) (52f + difficulty * 48f) else 0f

            val isGroundedBuilding = (pType == PlatformType.SOLID || pType == PlatformType.SLIPPERY)
            platforms.add(
                LevelPlatform(
                    id = platId++,
                    x = nextX,
                    y = nextY,
                    width = width,
                    height = if (isGroundedBuilding) 260f else 28f,
                    type = pType,
                    moveDx = moveDx,
                    moveDy = moveDy,
                    moveSpeed = 1.2f + difficulty * 1.1f,
                    phaseOffset = seg * 0.8f,
                    hasWallPillar = isGroundedBuilding
                )
            )

            // Rich Architecture & Rooftop Props on Grounded City/Desert Segments
            if (isGroundedBuilding) {
                when (seg % 4) {
                    0 -> {
                        props.add(LevelProp(propId++, nextX + 34f, nextY, PropType.MUD_HOUSE, 1.0f))
                        props.add(LevelProp(propId++, nextX + width - 34f, nextY, PropType.TORCH_BRAZIER, 1f))
                    }
                    1 -> {
                        props.add(LevelProp(propId++, nextX + width * 0.25f, nextY, PropType.WAR_BANNER, 1f))
                        props.add(LevelProp(propId++, nextX + width * 0.80f, nextY, PropType.PALM_TREE, 0.95f))
                    }
                    2 -> {
                        props.add(LevelProp(propId++, nextX + width * 0.5f, nextY, PropType.KUSH_OBELISK, 1f))
                    }
                    else -> {
                        props.add(LevelProp(propId++, nextX + 28f, nextY, PropType.TORCH_BRAZIER, 1f))
                        props.add(LevelProp(propId++, nextX + width - 28f, nextY, PropType.WAR_BANNER, 1f))
                    }
                }

                // Multi-tiered high parkour balcony / rooftop on wide solid segments!
                if (!isCheckpointSeg && width >= 225f && rng.nextFloat() < 0.45f) {
                    val roofW = width * 0.52f
                    val roofX = nextX + (width - roofW) / 2f
                    val roofY = (nextY - 122f).coerceAtLeast(165f)
                    platforms.add(
                        LevelPlatform(
                            id = platId++,
                            x = roofX,
                            y = roofY,
                            width = roofW,
                            height = 24f,
                            type = PlatformType.SOLID
                        )
                    )
                    collectibles.add(LevelCollectible(colId++, roofX + roofW * 0.35f, roofY - 40f, CollectibleType.COIN))
                    collectibles.add(LevelCollectible(colId++, roofX + roofW * 0.65f, roofY - 40f, CollectibleType.GEM))
                    breakables.add(LevelBreakable(breakId++, roofX + roofW * 0.5f, roofY, BreakableType.SUPPLY_CRATE))
                }
            }

            // Breakable clay jars/crates on normal solid segments
            if (isGroundedBuilding && !isCheckpointSeg && rng.nextFloat() < 0.55f) {
                val bType = if (rng.nextBoolean()) BreakableType.CLAY_JAR else BreakableType.SUPPLY_CRATE
                breakables.add(LevelBreakable(breakId++, nextX + width - 38f, nextY, bType))
            }

            // Toxic Gas Geysers in canyons & gas biomes (starts from stage 8, heavy in gas biomes!)
            val gasChance = when {
                clampedStage < 7 -> 0f
                biome.hasToxicGas -> 0.42f + difficulty * 0.25f
                else -> 0.20f + difficulty * 0.20f
            }
            if (!isCheckpointSeg && isGroundedBuilding && width >= 200f && rng.nextFloat() < gasChance) {
                hazards.add(
                    LevelHazard(
                        id = hazId++,
                        x = nextX + width * 0.35f,
                        y = nextY - 96f,
                        width = 64f,
                        height = 96f,
                        type = HazardType.TOXIC_GAS,
                        speed = 1.1f,
                        phase = seg * 1.3f
                    )
                )
            }

            // Bounce drum gives upper arc coins
            if (pType == PlatformType.BOUNCE_DRUM) {
                collectibles.add(LevelCollectible(colId++, nextX + width / 2f, nextY - 110f, CollectibleType.COIN))
                collectibles.add(LevelCollectible(colId++, nextX + width / 2f, nextY - 165f, CollectibleType.COIN))
            }

            // Checkpoint or Loot
            if (isCheckpointSeg) {
                checkpoints.add(LevelCheckpoint(cpId++, nextX + width * 0.42f, nextY))
                collectibles.add(LevelCollectible(colId++, nextX + width * 0.72f, nextY - 42f, CollectibleType.HEART))
            } else {
                val coinCount = rng.nextInt(1, 4)
                for (c in 0 until coinCount) {
                    val cx = nextX + 26f + c * 36f
                    if (cx < nextX + width - 18f) {
                        collectibles.add(LevelCollectible(colId++, cx, nextY - 42f - (c % 2) * 18f, CollectibleType.COIN))
                    }
                }
                if (seg == segmentCount - 2 || (seg == 3 && clampedStage % 3 == 0)) {
                    collectibles.add(LevelCollectible(colId++, nextX + width / 2f, nextY - 90f, CollectibleType.GEM))
                }
            }

            // Hazards: Spikes & Pendulum Axes & Sawblades
            if (!isCheckpointSeg && isGroundedBuilding && width >= 185f) {
                val hRoll = rng.nextFloat()
                if (hRoll < 0.36f + difficulty * 0.34f) {
                    val spikeW = if (width >= 260f && rng.nextFloat() < 0.45f) 60f else 36f
                    val spikeX = nextX + width * 0.45f
                    val hType = if (clampedStage >= 12 && rng.nextFloat() < 0.35f) HazardType.POPUP_SPIKE else HazardType.SPIKE_UP
                    hazards.add(
                        LevelHazard(
                            id = hazId++,
                            x = spikeX,
                            y = nextY - 24f,
                            width = spikeW,
                            height = 24f,
                            type = hType,
                            phase = seg * 0.9f
                        )
                    )
                }
            }

            if (!isCheckpointSeg && clampedStage >= 4 && rng.nextFloat() < 0.25f + difficulty * 0.35f) {
                if (clampedStage >= 10 && rng.nextBoolean()) {
                    // Swinging Pendulum Axe!
                    hazards.add(
                        LevelHazard(
                            id = hazId++,
                            x = nextX - gap * 0.45f,
                            y = nextY - 170f,
                            width = 36f,
                            height = 120f,
                            type = HazardType.PENDULUM_AXE,
                            speed = 2.2f + difficulty * 1.4f,
                            phase = seg * 1.2f
                        )
                    )
                } else {
                    val sawHorizontal = rng.nextBoolean()
                    hazards.add(
                        LevelHazard(
                            id = hazId++,
                            x = if (sawHorizontal) nextX + width * 0.25f else nextX - gap * 0.45f,
                            y = nextY - 62f,
                            width = 38f,
                            height = 38f,
                            type = HazardType.SAW_BLADE,
                            moveDx = if (sawHorizontal) min(95f, width * 0.45f) else 0f,
                            moveDy = if (!sawHorizontal) 72f + difficulty * 32f else 0f,
                            speed = 1.6f + difficulty * 1.8f,
                            phase = seg * 1.1f
                        )
                    )
                }
            }

            // Smart Enemy Spawning (Human Soldiers, Shield Guards, Assassins, Archers, Beasts)
            if (!isCheckpointSeg && isGroundedBuilding && width >= 175f) {
                val spawnEnemy = rng.nextFloat() < (0.45f + difficulty * 0.42f)
                if (spawnEnemy) {
                    val eType = when {
                        clampedStage < 4 -> if (rng.nextBoolean()) EnemyType.SCORPION else EnemyType.SHADOW_ARCHER
                        clampedStage < 10 -> listOf(EnemyType.SHIELD_GUARD, EnemyType.SCORPION, EnemyType.SHADOW_ARCHER)[rng.nextInt(3)]
                        clampedStage < 22 -> listOf(EnemyType.SHIELD_GUARD, EnemyType.SHADOW_ARCHER, EnemyType.FIRE_IMP, EnemyType.SHADOW_ASSASSIN)[rng.nextInt(4)]
                        else -> EnemyType.entries[rng.nextInt(EnemyType.entries.size)]
                    }
                    val scaledHp = eType.baseHp + (clampedStage / 32)
                    val spawnY = if (eType == EnemyType.FIRE_IMP) nextY - 105f else nextY - eType.height
                    enemies.add(
                        LevelEnemy(
                            id = enemyId++,
                            type = eType,
                            startX = nextX + width * 0.62f,
                            startY = spawnY,
                            patrolLeft = nextX + 16f,
                            patrolRight = nextX + width - 16f,
                            hp = scaledHp
                        )
                    )
                }
            }

            curX = nextX + width + moveDx
            curY = nextY
        }

        // Final Temple / City Victory Arch Platform
        val goalPlatX = curX + 82f
        val goalPlatY = (curY - 10f).coerceIn(270f, 540f)
        platforms.add(
            LevelPlatform(
                id = platId++,
                x = goalPlatX,
                y = goalPlatY,
                width = 280f,
                height = 240f,
                type = PlatformType.SOLID,
                hasWallPillar = true
            )
        )
        props.add(LevelProp(propId++, goalPlatX + 60f, goalPlatY, PropType.TORCH_BRAZIER, 1f))
        props.add(LevelProp(propId++, goalPlatX + 225f, goalPlatY, PropType.KUSH_OBELISK, 1.15f))

        val worldWidth = goalPlatX + 340f
        hazards.add(
            LevelHazard(
                id = hazId++,
                x = 0f,
                y = WORLD_HEIGHT - 32f,
                width = worldWidth,
                height = 32f,
                type = HazardType.LAVA_PIT
            )
        )

        val wind = if (biome.hasWind) {
            val dir = if (clampedStage % 2 == 0) -1f else 1f
            dir * (45f + difficulty * 70f)
        } else {
            0f
        }

        return LevelData(
            stageNumber = clampedStage,
            titleAr = GameStoryAndLore.stageTitleAr(clampedStage),
            biome = biome,
            worldWidth = worldWidth,
            worldHeight = WORLD_HEIGHT,
            spawnX = 64f,
            spawnY = BASE_GROUND_Y - 68f,
            goalX = goalPlatX + 160f,
            goalY = goalPlatY,
            platforms = platforms,
            hazards = hazards,
            collectibles = collectibles,
            checkpoints = checkpoints,
            enemies = enemies,
            breakables = breakables,
            npcs = npcs,
            props = props,
            bossType = null,
            windStrength = wind,
            parTimeMs = (26000L + segmentCount * 3500L)
        )
    }

    private fun generateBossArena(stageNumber: Int, biome: BiomeId, boss: BossType): LevelData {
        val arenaWidth = 1120f
        val floorY = 550f
        val platforms = listOf(
            LevelPlatform(1, 16f, floorY, arenaWidth - 32f, 220f, PlatformType.SOLID, hasWallPillar = true),
            LevelPlatform(2, 80f, 405f, 180f, 24f, PlatformType.SOLID),
            LevelPlatform(3, arenaWidth - 260f, 405f, 180f, 24f, PlatformType.SOLID),
            LevelPlatform(4, arenaWidth / 2f - 110f, 295f, 220f, 24f, PlatformType.SOLID),
            LevelPlatform(5, 300f, floorY - 10f, 82f, 26f, PlatformType.BOUNCE_DRUM),
            LevelPlatform(6, arenaWidth - 382f, floorY - 10f, 82f, 26f, PlatformType.BOUNCE_DRUM)
        )

        val hazards = mutableListOf(
            LevelHazard(1, 0f, WORLD_HEIGHT - 30f, arenaWidth, 30f, HazardType.LAVA_PIT)
        )
        if (stageNumber >= 40) {
            hazards.add(
                LevelHazard(
                    id = 2,
                    x = arenaWidth * 0.34f,
                    y = floorY - 90f,
                    width = 64f,
                    height = 90f,
                    type = HazardType.TOXIC_GAS,
                    phase = 0.5f
                )
            )
            hazards.add(
                LevelHazard(
                    id = 3,
                    x = arenaWidth * 0.62f,
                    y = floorY - 90f,
                    width = 64f,
                    height = 90f,
                    type = HazardType.TOXIC_GAS,
                    phase = 2.1f
                )
            )
        }
        if (stageNumber >= 60) {
            hazards.add(
                LevelHazard(
                    id = 4,
                    x = arenaWidth / 2f - 28f,
                    y = 195f,
                    width = 38f,
                    height = 38f,
                    type = HazardType.SAW_BLADE,
                    moveDx = 210f,
                    speed = 1.6f + (stageNumber / 60f)
                )
            )
        }

        val props = listOf(
            LevelProp(1, 70f, floorY, PropType.PALACE_ARCH, 1.25f),
            LevelProp(2, 230f, floorY, PropType.TORCH_BRAZIER, 1.1f),
            LevelProp(3, arenaWidth / 2f, floorY, PropType.KUSH_OBELISK, 1.2f),
            LevelProp(4, arenaWidth - 230f, floorY, PropType.TORCH_BRAZIER, 1.1f),
            LevelProp(5, arenaWidth - 95f, floorY, PropType.WAR_BANNER, 1.2f)
        )

        val breakables = listOf(
            LevelBreakable(1, 135f, 405f, BreakableType.CLAY_JAR),
            LevelBreakable(2, arenaWidth - 135f, 405f, BreakableType.CLAY_JAR)
        )

        val collectibles = listOf(
            LevelCollectible(1, 170f, 360f, CollectibleType.HEART),
            LevelCollectible(2, arenaWidth - 170f, 360f, CollectibleType.HEART),
            LevelCollectible(3, arenaWidth / 2f, 245f, CollectibleType.GEM),
            LevelCollectible(4, arenaWidth / 2f - 50f, 250f, CollectibleType.COIN),
            LevelCollectible(5, arenaWidth / 2f + 50f, 250f, CollectibleType.COIN)
        )

        return LevelData(
            stageNumber = stageNumber,
            titleAr = "مواجهة القائد: ${boss.nameAr}",
            biome = biome,
            worldWidth = arenaWidth,
            worldHeight = WORLD_HEIGHT,
            spawnX = 95f,
            spawnY = floorY - 68f,
            goalX = arenaWidth - 95f,
            goalY = floorY,
            platforms = platforms,
            hazards = hazards,
            collectibles = collectibles,
            checkpoints = emptyList(),
            enemies = emptyList(),
            breakables = breakables,
            npcs = emptyList(),
            props = props,
            bossType = boss,
            windStrength = 0f,
            parTimeMs = 70000L
        )
    }
}
