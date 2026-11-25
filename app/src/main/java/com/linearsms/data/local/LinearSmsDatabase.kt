package com.linearsms.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.linearsms.data.local.dao.FilterRuleDao
import com.linearsms.data.local.dao.SmsDao
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SmsMessageEntity

@Database(
    entities = [
        SmsMessageEntity::class,
        FilterRuleEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class LinearSmsDatabase : RoomDatabase() {

    abstract fun smsDao(): SmsDao
    abstract fun filterRuleDao(): FilterRuleDao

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
