package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val masterKey: String = "SPORTSX999",
    val adUrl: String = "https://www.google.com",
    val isAdEnabled: Boolean = true,
    val totalAdClicks: Int = 0,
    val forceOpensCount: Int = 1
)
