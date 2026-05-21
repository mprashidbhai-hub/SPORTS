package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val teamA: String,
    val teamB: String,
    val teamACountryCode: String, // e.g. "BD", "IN", "AU", "US", "BR", "AR"
    val teamBCountryCode: String,
    val category: String, // "Cricket" or "Football"
    val leagueName: String,
    val streamUrl: String,
    val status: String, // "LIVE", "UPCOMING", "FINISHED"
    val scoreState: String, // "250/2 (45.1)" or "0 - 0"
    val isBlinking: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)
