package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: GameDao) {

    fun observeProfile(): Flow<PlayerProfile?> = dao.observeProfile()

    fun observeStageRecords(): Flow<Map<Int, StageRecord>> =
        dao.observeStageRecords().map { list -> list.associateBy { it.stageNumber } }

    suspend fun ensureProfileExists() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfile())
        }
    }

    suspend fun recordStageClear(
        stageNumber: Int,
        coinsEarned: Long,
        gemsEarned: Long,
        killsEarned: Long,
        deathsInRun: Long,
        clearTimeMs: Long,
        stars: Int
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfile()
        val existing = dao.getStageRecord(stageNumber)

        val clampedStars = stars.coerceIn(1, 3).toLong()
        val clampedTime = clearTimeMs.coerceIn(100L, 36000000L)
        val updatedRecord = if (existing == null) {
            StageRecord(
                stageNumber = stageNumber,
                cleared = true,
                stars = clampedStars,
                bestTimeMs = clampedTime,
                deathsInStage = deathsInRun.coerceAtLeast(0L)
            )
        } else {
            existing.copy(
                cleared = true,
                stars = maxOf(existing.stars, clampedStars),
                bestTimeMs = if (existing.bestTimeMs == 0L) clampedTime else minOf(existing.bestTimeMs, clampedTime)
            )
        }
        dao.upsertStageRecord(updatedRecord)

        val bossCount = dao.countDefeatedBosses().toLong().coerceAtMost(6L)
        val newHighest = maxOf(
            profile.highestUnlockedStage.toInt(),
            (stageNumber + 1).coerceAtMost(120)
        ).toLong()

        dao.upsertProfile(
            profile.copy(
                highestUnlockedStage = newHighest,
                coins = (profile.coins + coinsEarned.coerceAtLeast(0L)).coerceAtMost(99999999L),
                gems = (profile.gems + gemsEarned.coerceAtLeast(0L)).coerceAtMost(9999999L),
                totalKills = (profile.totalKills + killsEarned.coerceAtLeast(0L)).coerceAtMost(99999999L),
                bossesDefeatedCount = bossCount
            )
        )
    }

    suspend fun recordDeath(stageNumber: Int) {
        val profile = dao.getProfileOnce() ?: PlayerProfile()
        dao.upsertProfile(
            profile.copy(totalDeaths = (profile.totalDeaths + 1L).coerceAtMost(99999999L))
        )
        val existing = dao.getStageRecord(stageNumber)
        if (existing == null) {
            dao.upsertStageRecord(
                StageRecord(stageNumber = stageNumber, deathsInStage = 1L)
            )
        } else {
            dao.upsertStageRecord(
                existing.copy(deathsInStage = (existing.deathsInStage + 1L).coerceAtMost(9999999L))
            )
        }
    }

    suspend fun purchaseUpgrade(upgradeType: ShopUpgradeType): Result<Unit> {
        val profile = dao.getProfileOnce() ?: PlayerProfile()
        val currentLevel = profile.getUpgradeLevel(upgradeType)
        if (currentLevel >= upgradeType.maxLevel) {
            return Result.failure(IllegalStateException("تم الوصول للحد الأقصى للتطوير"))
        }
        val coinCost = upgradeType.nextCoinCost(currentLevel)
        val gemCost = upgradeType.nextGemCost(currentLevel)
        if (profile.coins < coinCost || profile.gems < gemCost) {
            return Result.failure(IllegalStateException("الرصيد غير كافٍ للتطوير"))
        }
        val updated = profile
            .copy(
                coins = (profile.coins - coinCost).coerceAtLeast(0L),
                gems = (profile.gems - gemCost).coerceAtLeast(0L)
            )
            .withUpgradeLevel(upgradeType, (currentLevel + 1L))
        dao.upsertProfile(updated)
        return Result.success(Unit)
    }
}
