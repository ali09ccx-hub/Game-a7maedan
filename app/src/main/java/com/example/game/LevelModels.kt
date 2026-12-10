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
    val phaseOffset: Float = 0f,
    val hasWallPillar: Boolean = false
)

enum class HazardType {
    SPIKE_UP,
    POPUP_SPIKE,
    SAW_BLADE,
    LAVA_PIT,
    TOXIC_GAS,
    PENDULUM_AXE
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

enum class EnemyType(
    val baseHp: Int,
    val speed: Float,
    val width: Float,
    val height: Float
) {
    SCORPION(2, 95f, 48f, 36f),
    SHADOW_ARCHER(3, 75f, 38f, 64f),
    FIRE_IMP(3, 120f, 48f, 44f),
    SHIELD_GUARD(4, 70f, 42f, 68f),
    SHADOW_ASSASSIN(3, 165f, 38f, 64f),
    STONE_SENTINEL(6, 58f, 54f, 78f)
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

enum class BreakableType {
    CLAY_JAR,
    SUPPLY_CRATE
}

data class LevelBreakable(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: BreakableType
)

data class LevelNpc(
    val id: Int,
    val x: Float,
    val y: Float,
    val portraitId: SpeakerPortraitId,
    val nameAr: String,
    val titleAr: String,
    val quoteAr: String
)

enum class PropType {
    PALM_TREE,
    TORCH_BRAZIER,
    WAR_BANNER,
    KUSH_OBELISK,
    PALACE_ARCH,
    MUD_HOUSE
}

data class LevelProp(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: PropType,
    val scale: Float = 1f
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
    val breakables: List<LevelBreakable>,
    val npcs: List<LevelNpc>,
    val props: List<LevelProp>,
    val bossType: BossType? = null,
    val windStrength: Float = 0f,
    val parTimeMs: Long = 35000L
)
