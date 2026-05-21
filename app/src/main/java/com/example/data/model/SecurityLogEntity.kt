package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "security_logs")
data class SecurityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val actionType: String, // "SECRET_ZONE_ACCESSED", "CORRECT_KEY_ENTERED", "INCORRECT_KEY_ATTEMPT", "XSS_ATTACK_PREVENTED", "QUERY_SQLI_BLOCKED", "UNAUTHORIZED_WRITE_BLOCKED"
    val details: String,
    val timestamp: Long = System.currentTimeMillis(),
    val ipAddress: String = "192.168.1.137",
    val status: String = "BLOCKED" // "ALERT", "SUCCESS", "BLOCKED"
)
