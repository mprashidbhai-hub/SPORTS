package com.example.data.dao

import androidx.room.*
import com.example.data.model.AppConfigEntity
import com.example.data.model.MatchEntity
import com.example.data.model.NoticeEntity
import com.example.data.model.SecurityLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SportsDao {
    // Matches Queries
    @Query("SELECT * FROM matches ORDER BY timestamp DESC")
    fun getAllMatches(): Flow<List<MatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchEntity)

    @Update
    suspend fun updateMatch(match: MatchEntity)

    @Query("DELETE FROM matches WHERE id = :id")
    suspend fun deleteMatchById(id: Int)

    // Notice Queries
    @Query("SELECT * FROM notices WHERE id = 1 LIMIT 1")
    fun getNoticeFlow(): Flow<NoticeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateNotice(notice: NoticeEntity)

    // AppConfig Queries
    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    fun getAppConfigFlow(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    suspend fun getAppConfigDirect(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateConfig(config: AppConfigEntity)

    // SecurityLog Queries
    @Query("SELECT * FROM security_logs ORDER BY timestamp DESC")
    fun getSecurityLogs(): Flow<List<SecurityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecurityLog(log: SecurityLogEntity)

    @Query("DELETE FROM security_logs")
    suspend fun clearSecurityLogs()
}
