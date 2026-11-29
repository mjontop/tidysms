package com.linearsms.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.MessageStatus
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
        SELECT * FROM messages 
        WHERE (:threadId > 0 AND threadId = :threadId) OR address = :address 
        ORDER BY date ASC
    """)
    fun getMessagesByThreadOrAddress(threadId: Long, address: String): Flow<List<SmsMessageEntity>>

    @Query("SELECT threadId FROM messages WHERE address = :address LIMIT 1")
    suspend fun getThreadIdForAddress(address: String): Long?

    @Query("""
        SELECT * FROM messages 
        WHERE id IN (
            SELECT id FROM (
                SELECT id, MAX(date) 
                FROM messages 
                WHERE isArchived = 0 AND category = :category 
                GROUP BY address
            )
        )
        ORDER BY date DESC
    """)
    fun getActiveConversationsByCategory(category: String): Flow<List<SmsMessageEntity>>

    @Query("""
        SELECT * FROM messages 
        WHERE id IN (
            SELECT id FROM (
                SELECT id, MAX(date) 
                FROM messages 
                WHERE isArchived = 1
                GROUP BY address
            )
        )
        ORDER BY date DESC
    """)
    fun getArchivedConversations(): Flow<List<SmsMessageEntity>>

    @Query("""
        SELECT * FROM messages 
        WHERE id IN (
            SELECT id FROM (
                SELECT id, MAX(date) 
                FROM messages 
                GROUP BY address
            )
        )
        ORDER BY date DESC
    """)
    fun getAllConversations(): Flow<List<SmsMessageEntity>>

    @Query("""
        SELECT * FROM messages 
        WHERE id IN (
            SELECT id FROM (
                SELECT id, MAX(date) 
                FROM messages 
                WHERE matchedRuleId = :ruleId
                GROUP BY address
            )
        )
        ORDER BY date DESC
    """)
    fun getConversationsByMatchedRule(ruleId: Long): Flow<List<SmsMessageEntity>>

    @Query("""
        UPDATE messages 
        SET isArchived = 1, matchedRuleId = :ruleId 
        WHERE (matchedRuleId IS NULL OR matchedRuleId = 0) AND body LIKE '%' || :keyword || '%'
    """)
    suspend fun tagAndArchiveByKeyword(ruleId: Long, keyword: String): Int

    @Query("""
        UPDATE messages 
        SET isArchived = 1, matchedRuleId = :ruleId 
        WHERE (matchedRuleId IS NULL OR matchedRuleId = 0) AND address = :sender
    """)
    suspend fun tagAndArchiveBySender(ruleId: Long, sender: String): Int

    @Query("""
        UPDATE messages 
        SET isArchived = 1, matchedRuleId = :ruleId 
        WHERE (matchedRuleId IS NULL OR matchedRuleId = 0) AND address = :sender AND body LIKE '%' || :keyword || '%'
    """)
    suspend fun tagAndArchiveBySenderAndKeyword(ruleId: Long, sender: String, keyword: String): Int

    @Query("SELECT COUNT(*) FROM messages WHERE threadId = :threadId AND isRead = 0")
    fun getUnreadCountForThread(threadId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE isRead = 0 AND isArchived = 0")
    fun getTotalUnreadCount(): Flow<Int>

    @Query("UPDATE messages SET isRead = 1 WHERE threadId = :threadId")
    suspend fun markThreadAsRead(threadId: Long)

    @Query("UPDATE messages SET isRead = 1 WHERE threadId IN (:threadIds)")
    suspend fun markThreadsAsRead(threadIds: List<Long>)

    @Query("UPDATE messages SET isArchived = :isArchived WHERE threadId = :threadId")
    suspend fun setThreadArchived(threadId: Long, isArchived: Boolean)

    @Query("UPDATE messages SET isArchived = :isArchived WHERE threadId IN (:threadIds)")
    suspend fun setThreadsArchived(threadIds: List<Long>, isArchived: Boolean)

    @Query("UPDATE messages SET status = :status WHERE id = :messageId")
    suspend fun updateMessageStatus(messageId: Long, status: MessageStatus)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: Long)

    @Query("DELETE FROM messages WHERE threadId = :threadId")
    suspend fun deleteThread(threadId: Long)

    @Query("DELETE FROM messages WHERE threadId IN (:threadIds)")
    suspend fun deleteThreads(threadIds: List<Long>)

    @Query("SELECT telephonyId FROM messages WHERE telephonyId IS NOT NULL")
    suspend fun getAllImportedTelephonyIds(): List<Long>

    @Query("SELECT MAX(date) FROM messages WHERE telephonyId IS NOT NULL")
    suspend fun getLatestImportedDate(): Long?

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getMessageCount(): Int

    @Query("SELECT DISTINCT address FROM messages")
    suspend fun getAllDistinctAddresses(): List<String>

    @Query("UPDATE messages SET category = :newCategory WHERE address = :address")
    suspend fun updateCategoryForAddress(address: String, newCategory: String)

    @Query("UPDATE messages SET category = :newCategory WHERE address IN (:addresses)")
    suspend fun updateCategoryForAddresses(addresses: List<String>, newCategory: String)

    @Query("""
        SELECT * FROM messages 
        WHERE (category = 'OTP' OR extractedOtp IS NOT NULL) 
        AND date < :cutoffTimestamp
    """)
    suspend fun getExpiredOtpMessages(cutoffTimestamp: Long): List<SmsMessageEntity>

    @Query("""
        DELETE FROM messages 
        WHERE (category = 'OTP' OR extractedOtp IS NOT NULL) 
        AND date < :cutoffTimestamp
    """)
    suspend fun deleteExpiredOtpMessages(cutoffTimestamp: Long): Int
}
