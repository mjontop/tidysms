package com.linearsms.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey
    val id: String, // e.g. "PERSONAL", "BANKING", "BUSINESS", or "cat_xyz"
    val name: String,
    val emoji: String,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
