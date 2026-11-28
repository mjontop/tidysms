package com.linearsms.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.SenderCategoryOverrideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query("SELECT * FROM custom_categories ORDER BY isBuiltIn DESC, createdAt ASC")
    fun getAllCategories(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT * FROM custom_categories ORDER BY isBuiltIn DESC, createdAt ASC")
    suspend fun getAllCategoriesSync(): List<CustomCategoryEntity>

    @Query("SELECT * FROM custom_categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: String): CustomCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CustomCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CustomCategoryEntity>)

    @Update
    suspend fun updateCategory(category: CustomCategoryEntity)

    @Query("UPDATE custom_categories SET name = :newName, emoji = :newEmoji WHERE id = :id AND isBuiltIn = 0")
    suspend fun updateCustomCategory(id: String, newName: String, newEmoji: String)

    @Delete
    suspend fun deleteCategory(category: CustomCategoryEntity)

    @Query("DELETE FROM custom_categories WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCategoryById(id: String)

    // Overrides
    @Query("SELECT * FROM sender_category_overrides")
    fun getAllOverrides(): Flow<List<SenderCategoryOverrideEntity>>

    @Query("SELECT * FROM sender_category_overrides")
    suspend fun getAllOverridesSync(): List<SenderCategoryOverrideEntity>

    @Query("SELECT categoryId FROM sender_category_overrides WHERE senderAddress = :address LIMIT 1")
    suspend fun getOverrideForAddress(address: String): String?

    @Query("SELECT categoryId FROM sender_category_overrides WHERE senderAddress = :address LIMIT 1")
    fun getOverrideForAddressFlow(address: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverride(override: SenderCategoryOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverrides(overrides: List<SenderCategoryOverrideEntity>)

    @Query("DELETE FROM sender_category_overrides WHERE senderAddress = :address")
    suspend fun removeOverrideForAddress(address: String)

    @Query("DELETE FROM sender_category_overrides WHERE senderAddress IN (:addresses)")
    suspend fun removeOverridesForAddresses(addresses: List<String>)

    @Query("DELETE FROM sender_category_overrides WHERE categoryId = :categoryId")
    suspend fun removeOverridesForCategory(categoryId: String)

    @Query("SELECT senderAddress FROM sender_category_overrides WHERE categoryId = :categoryId")
    suspend fun getAddressesForCategory(categoryId: String): List<String>
}
