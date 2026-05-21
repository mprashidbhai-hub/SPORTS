package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notices")
data class NoticeEntity(
    @PrimaryKey val id: Int = 1,
    val noticeText: String,
    val isActive: Boolean = true
)
