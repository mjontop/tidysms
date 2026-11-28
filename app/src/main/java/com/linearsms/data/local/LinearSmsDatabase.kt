package com.linearsms.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.linearsms.data.local.dao.CategoryDao
import com.linearsms.data.local.dao.FilterRuleDao
import com.linearsms.data.local.dao.SmsDao
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SenderCategoryOverrideEntity
import com.linearsms.data.local.entity.SmsMessageEntity

@Database(
    entities = [
        SmsMessageEntity::class,
        FilterRuleEntity::class,
        CustomCategoryEntity::class,
        SenderCategoryOverrideEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class LinearSmsDatabase : RoomDatabase() {

    abstract fun smsDao(): SmsDao
    abstract fun filterRuleDao(): FilterRuleDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: LinearSmsDatabase? = null

        fun getInstance(context: Context): LinearSmsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LinearSmsDatabase::class.java,
                    "linear_sms.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
