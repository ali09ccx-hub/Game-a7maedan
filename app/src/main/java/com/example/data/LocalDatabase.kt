package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfile?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfile)

    @Query("SELECT * FROM stage_records")
    fun observeStageRecords(): Flow<List<StageRecord>>

    @Query("SELECT * FROM stage_records WHERE stageNumber = :stageNumber")
    suspend fun getStageRecord(stageNumber: Int): StageRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStageRecord(record: StageRecord)

    @Query("SELECT COUNT(*) FROM stage_records WHERE cleared = 1 AND stageNumber IN (20, 40, 60, 80, 100, 120)")
    suspend fun countDefeatedBosses(): Int
}

@Database(
    entities = [PlayerProfile::class, StageRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kush_legend_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
