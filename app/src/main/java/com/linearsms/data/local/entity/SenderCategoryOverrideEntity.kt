package com.linearsms.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sender_category_overrides")
data class SenderCategoryOverrideEntity(
    @PrimaryKey
    val senderAddress: String, // Normalized address
    val categoryId: String,    // ID of CustomCategoryEntity (e.g. "BANKING", "cat_xyz")
    val updatedAt: Long = System.currentTimeMillis()
)
