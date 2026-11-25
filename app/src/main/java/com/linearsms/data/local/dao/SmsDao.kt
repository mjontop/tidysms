package com.linearsms.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.SmsCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: SmsMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessages(messages: List<SmsMessageEntity>): List<Long>

    @Update
    suspend fun updateMessage(message: SmsMessageEntity)

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY date ASC")
    fun getMessagesByThread(threadId: Long): Flow<List<SmsMessageEntity>>

    @Query("SELECT * FROM messages WHERE address = :address ORDER BY date ASC")
    fun getMessagesByAddress(address: String): Flow<List<SmsMessageEntity>>

    @Query("""
        SELECT m.* FROM messages m
        INNER JOIN (
            SELECT address, MAX(date) AS max_date
            FROM messages
            WHERE isArchived = 0 AND category = :category
            GROUP BY address
        ) latest ON m.address = latest.address AND m.date = latest.max_date
        ORDER BY m.date DESC
    """)
    fun getActiveConversationsByCategory(category: SmsCategory): Flow<List<SmsMessageEntity>>

    @Query("""
        SELECT m.* FROM messages m
        INNER JOIN (
            SELECT address, MAX(date) AS max_date
            FROM messages
            WHERE isArchived = 1
            GROUP BY address
        ) latest ON m.address = latest.address AND m.date = latest.max_date
        ORDER BY m.date DESC
    """)
    fun getArchivedConversations(): Flow<List<SmsMessageEntity>>

    @Query("SELECT COUNT(*) FROM messages WHERE threadId = :threadId AND isRead = 0")
    fun getUnreadCountForThread(threadId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE isRead = 0 AND isArchived = 0")
    fun getTotalUnreadCount(): Flow<Int>

    @Query("UPDATE messages SET isRead = 1 WHERE threadId = :threadId")
    suspend fun markThreadAsRead(threadId: Long)

    @Query("UPDATE messages SET isArchived = :isArchived WHERE threadId = :threadId")
    suspend fun setThreadArchived(threadId: Long, isArchived: Boolean)

    @Query("DELETE FROM messages WHERE threadId = :threadId")
    suspend fun deleteThread(threadId: Long)

    @Query("SELECT telephonyId FROM messages WHERE telephonyId IS NOT NULL")
    suspend fun getAllImportedTelephonyIds(): List<Long>

    @Query("SELECT MAX(date) FROM messages WHERE telephonyId IS NOT NULL")
    suspend fun getLatestImportedDate(): Long?

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getMessageCount(): Int
}
