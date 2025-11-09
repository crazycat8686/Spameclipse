package com.example.spameclipse
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val text: String,
    val label: String,
    val score: Int,
    val timestamp: Long = System.currentTimeMillis() // <---- add this
)
