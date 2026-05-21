package com.example.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.data.dao.SportsDao
import com.example.data.model.AppConfigEntity
import com.example.data.model.MatchEntity
import com.example.data.model.NoticeEntity
import com.example.data.model.SecurityLogEntity

@Database(
    entities = [
        MatchEntity::class,
        NoticeEntity::class,
        AppConfigEntity::class,
        SecurityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sportsDao(): SportsDao
}
