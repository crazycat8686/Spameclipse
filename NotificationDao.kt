package com.example.spameclipse

import androidx.room.*

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT 10")
    suspend fun getLastTenNotifications(): List<NotificationEntity>

    @Query("SELECT * FROM notifications ORDER BY id DESC")
    fun getAllNotifications(): kotlinx.coroutines.flow.Flow<List<NotificationEntity>>
    @Update
    suspend fun update(notification: NotificationEntity)
}
