package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerId: String,
    val displayName: String,
    val avatarIndex: Int = 0,
    val avatarUri: String? = null,
    val coins: Int = 1500,
    val gems: Int = 25,
    val xp: Int = 120,
    val wins: Int = 0,
    val losses: Int = 0,
    val totalCaptures: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
)

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val modeId: String,
    val playerCount: Int,
    val winnerName: String,
    val winnerColorName: String,
    val playerWon: Boolean,
    val playerRank: Int,
    val capturesMade: Int,
    val coinsDelta: Int,
    val turnsCount: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PlayerProfileDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: PlayerProfileEntity)
}

@Dao
interface MatchRecordDao {
    @Query("SELECT * FROM match_records ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentMatches(): Flow<List<MatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(record: MatchRecordEntity)

    @Query("DELETE FROM match_records")
    suspend fun clearAll()
}

@Database(
    entities = [PlayerProfileEntity::class, MatchRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LudoDatabase : RoomDatabase() {
    abstract fun profileDao(): PlayerProfileDao
    abstract fun matchDao(): MatchRecordDao

    companion object {
        @Volatile
        private var INSTANCE: LudoDatabase? = null

        fun getInstance(context: Context): LudoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LudoDatabase::class.java,
                    "sk_shobhit_ludo.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
