package com.njust.warmcard.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.njust.warmcard.core.database.dao.WarmCardDao
import com.njust.warmcard.core.database.entity.MerchantRuleEntity
import com.njust.warmcard.core.database.entity.MonthSyncEntity
import com.njust.warmcard.core.database.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        MerchantRuleEntity::class,
        MonthSyncEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WarmCardDatabase : RoomDatabase() {
    abstract fun warmCardDao(): WarmCardDao

    companion object {
        fun build(context: Context): WarmCardDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                WarmCardDatabase::class.java,
                "warmcard.db"
            ).build()
        }
    }
}
