package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.database.AppDatabase
import com.example.data.repository.SportsRepository

class SportsXApplication : Application() {
    lateinit var database: AppDatabase
        private set

    lateinit var repository: SportsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "sportsx_database"
        ).fallbackToDestructiveMigration().build()

        repository = SportsRepository(database.sportsDao())
    }
}
