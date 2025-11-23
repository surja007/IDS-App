package com.ids.android.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.ids.android.data.dao.*
import com.ids.android.data.entities.*

@Database(
    entities = [
        DetectionLogEntity::class,
        AlertEntity::class,
        BlockedIpEntity::class,
        ModelMetricsEntity::class,
        CustomRuleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun detectionLogDao(): DetectionLogDao
    abstract fun alertDao(): AlertDao
    abstract fun blockedIpDao(): BlockedIpDao
    abstract fun modelMetricsDao(): ModelMetricsDao
    abstract fun customRuleDao(): CustomRuleDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ids_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
