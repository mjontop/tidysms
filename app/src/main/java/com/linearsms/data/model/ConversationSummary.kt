package com.linearsms.data.model

data class ConversationSummary(
    val threadId: Long,
    val senderAddress: String,
    val senderDisplayName: String?,
    val snippet: String,
    val timestamp: Long,
    val unreadCount: Int,
    val category: String,
    val isArchived: Boolean,
    val containsOtp: Boolean = false,
    val extractedOtp: String? = null,
    val photoUri: String? = null,
    val isPinned: Boolean = false,
    val isLastMessageSent: Boolean = false,
    val lastMessageStatus: MessageStatus = MessageStatus.SENT
)
