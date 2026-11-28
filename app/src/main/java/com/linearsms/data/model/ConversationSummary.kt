package com.linearsms.data.model

data class ConversationSummary(
    val threadId: Long,
    val senderAddress: String,
    val senderDisplayName: String?,
    val snippet: String,
    val timestamp: Long,
    val unreadCount: Int,
    val category: SmsCategory,
    val isArchived: Boolean,
    val containsOtp: Boolean = false,
    val extractedOtp: String? = null,
    val photoUri: String? = null,
    val isPinned: Boolean = false
)
