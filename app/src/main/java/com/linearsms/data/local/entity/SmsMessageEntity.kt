package com.linearsms.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.linearsms.data.model.MessageStatus
import com.linearsms.data.model.SmsCategory

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["threadId"]),
        Index(value = ["address"]),
        Index(value = ["category", "isArchived", "address", "date"]),
        Index(value = ["isArchived", "address", "date"]),
        Index(value = ["date"]),
        Index(value = ["telephonyId"])
    ]
)
data class SmsMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val telephonyId: Long? = null,
    val threadId: Long,
    val address: String,
    val contactName: String? = null,
    val body: String,
    val date: Long,
    val isRead: Boolean = false,
    val isSent: Boolean = false,
    val category: SmsCategory = SmsCategory.BUSINESS,
    val isArchived: Boolean = false,
    val matchedRuleId: Long? = null,
    val extractedOtp: String? = null,
    val status: MessageStatus = MessageStatus.SENT
)
