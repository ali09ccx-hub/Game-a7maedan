package com.example.game

enum class PlatformType {
    SOLID,
    CRUMBLING,
    BOUNCE_DRUM,
    MOVING,
    SLIPPERY,
    DISAPPEARING
}

data class LevelPlatform(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: PlatformType,
    val moveDx: Float = 0f,
    val moveDy: Float = 0f,
    val moveSpeed: Float = 1.4f,
    val phaseOffset: Float = 0f
)

enum class HazardType {
    SPIKE_UP,
    POPUP_SPIKE,
    SAW_BLADE,
    LAVA_PIT
}

data class LevelHazard(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: HazardType,
    val moveDx: Float = 0f,
    val moveDy: Float = 0f,
    val speed: Float = 2.0f,
    val phase: Float = 0f
)

enum class CollectibleType {
    COIN,
    GEM,
    HEART
}

data class LevelCollectible(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: CollectibleType
)

data class LevelCheckpoint(
    val id: Int,
    val x: Float,
    val y: Float
)

enum class EnemyType(val baseHp: Int, val speed: Float) {
    SCORPION(2, 85f),
    SHADOW_ARCHER(3, 35f),
    FIRE_IMP(2, 95f),
    STONE_SENTINEL(5, 55f)
}

data class LevelEnemy(
    val id: Int,
    val type: EnemyType,
    val startX: Float,
    val startY: Float,
    val patrolLeft: Float,
    val patrolRight: Float,
    val hp: Int
)

data class LevelData(
    val stageNumber: Int,
    val titleAr: String,
    val biome: BiomeId,
    val worldWidth: Float,
    val worldHeight: Float,
    val spawnX: Float,
    val spawnY: Float,
    val goalX: Float,
    val goalY: Float,
    val platforms: List<LevelPlatform>,
    val hazards: List<LevelHazard>,
    val collectibles: List<LevelCollectible>,
    val checkpoints: List<LevelCheckpoint>,
    val enemies: List<LevelEnemy>,
    val bossType: BossType? = null,
    val windStrength: Float = 0f,
    val parTimeMs: Long = 35000L
)
