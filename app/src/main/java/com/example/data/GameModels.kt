package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Entity(tableName = "player_profile")
data class PlayerProfile(
    @PrimaryKey val id: Int = 1,
    val heroTitle: String = "الأمير تهارقا - ود النيل",
    val highestUnlockedStage: Long = 1L,
    val coins: Long = 150L,
    val gems: Long = 3L,
    val totalDeaths: Long = 0L,
    val totalKills: Long = 0L,
    val maxHeartsLevel: Long = 0L,
    val spearPowerLevel: Long = 0L,
    val dashMasteryLevel: Long = 0L,
    val jabanaSpeedLevel: Long = 0L,
    val nileShieldLevel: Long = 0L,
    val amuletLuckLevel: Long = 0L,
    val bossesDefeatedCount: Long = 0L
) {
    fun getUpgradeLevel(type: ShopUpgradeType): Int = when (type) {
        ShopUpgradeType.KARKADE_HEARTS -> maxHeartsLevel.toInt()
        ShopUpgradeType.MEROE_SPEAR -> spearPowerLevel.toInt()
        ShopUpgradeType.GAZELLE_DASH -> dashMasteryLevel.toInt()
        ShopUpgradeType.JABANA_SPEED -> jabanaSpeedLevel.toInt()
        ShopUpgradeType.SAVANNA_SHIELD -> nileShieldLevel.toInt()
        ShopUpgradeType.NILE_AMULET -> amuletLuckLevel.toInt()
    }

    fun withUpgradeLevel(type: ShopUpgradeType, newLevel: Long): PlayerProfile = when (type) {
        ShopUpgradeType.KARKADE_HEARTS -> copy(maxHeartsLevel = newLevel)
        ShopUpgradeType.MEROE_SPEAR -> copy(spearPowerLevel = newLevel)
        ShopUpgradeType.GAZELLE_DASH -> copy(dashMasteryLevel = newLevel)
        ShopUpgradeType.JABANA_SPEED -> copy(jabanaSpeedLevel = newLevel)
        ShopUpgradeType.SAVANNA_SHIELD -> copy(nileShieldLevel = newLevel)
        ShopUpgradeType.NILE_AMULET -> copy(amuletLuckLevel = newLevel)
    }

    fun maxHearts(): Int = 3 + maxHeartsLevel.toInt()
    fun spearDamage(): Int = 1 + spearPowerLevel.toInt()
    fun dashCooldownSec(): Float = (1.15f - dashMasteryLevel * 0.14f).coerceAtLeast(0.42f)
    fun moveSpeedMultiplier(): Float = 1f + jabanaSpeedLevel * 0.07f
    fun shieldHitsPerStage(): Int = nileShieldLevel.toInt()
    fun coinBonusMultiplier(): Float = 1f + amuletLuckLevel * 0.25f
}

@Entity(tableName = "stage_records")
data class StageRecord(
    @PrimaryKey val stageNumber: Int,
    val cleared: Boolean = false,
    val stars: Long = 0L,
    val bestTimeMs: Long = 0L,
    val deathsInStage: Long = 0L
)

enum class ShopUpgradeType(
    val titleAr: String,
    val subtitleAr: String,
    val maxLevel: Int,
    val baseCoinCost: Long,
    val gemCostStartLevel: Int
) {
    KARKADE_HEARTS(
        titleAr = "كركدي القوة الملكي",
        subtitleAr = "يزيد عدد القلوب القصوى (+1 قلب لكل مستوى)",
        maxLevel = 6,
        baseCoinCost = 100L,
        gemCostStartLevel = 4
    ),
    MEROE_SPEAR(
        titleAr = "رمح مروي الذهبي",
        subtitleAr = "يضاعف قوة ضربات الرمح ضد الوحوش والزعماء",
        maxLevel = 6,
        baseCoinCost = 110L,
        gemCostStartLevel = 4
    ),
    GAZELLE_DASH(
        titleAr = "وثبة الغزال البرقية",
        subtitleAr = "يقلل زمن شحن الاندفاع ويزيد مسافته وحصانته",
        maxLevel = 5,
        baseCoinCost = 130L,
        gemCostStartLevel = 3
    ),
    JABANA_SPEED(
        titleAr = "قهوة الجبنة المحفّزة",
        subtitleAr = "يزيد سرعة الجري وخفة الحركة في المنصات الصعبة",
        maxLevel = 5,
        baseCoinCost = 95L,
        gemCostStartLevel = 3
    ),
    SAVANNA_SHIELD(
        titleAr = "درع السافانا الحامي",
        subtitleAr = "يمنحك طبقات درع تمتص الضربات في كل مرحلة",
        maxLevel = 5,
        baseCoinCost = 140L,
        gemCostStartLevel = 3
    ),
    NILE_AMULET(
        titleAr = "تميمة النيل الذهبية",
        subtitleAr = "تضاعف ذهب مروي المكتسب وتوسع جذب العملات",
        maxLevel = 5,
        baseCoinCost = 120L,
        gemCostStartLevel = 3
    );

    fun nextCoinCost(currentLevel: Int): Long {
        if (currentLevel >= maxLevel) return 0L
        return baseCoinCost * (currentLevel + 1) * (currentLevel + 2) / 2
    }

    fun nextGemCost(currentLevel: Int): Long {
        if (currentLevel >= maxLevel || currentLevel < gemCostStartLevel) return 0L
        return (currentLevel - gemCostStartLevel + 1).toLong() * 2L
    }
}
