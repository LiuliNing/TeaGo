package com.teago.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.teago.data.local.dao.MediaAssetDao
import com.teago.data.local.dao.TastingSessionDao
import com.teago.data.local.dao.TeaItemDao
import com.teago.data.local.entity.MediaAssetEntity
import com.teago.data.local.entity.TastingSessionEntity
import com.teago.data.local.entity.TeaItemEntity

/**
 * TeaGo 本地 Room 数据库（v1）。
 */
@Database(
    entities = [
        TeaItemEntity::class,
        TastingSessionEntity::class,
        MediaAssetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TeaGoDatabase : RoomDatabase() {
    abstract fun teaItemDao(): TeaItemDao
    abstract fun tastingSessionDao(): TastingSessionDao
    abstract fun mediaAssetDao(): MediaAssetDao

    companion object {
        @Volatile
        private var instance: TeaGoDatabase? = null

        fun getInstance(context: Context): TeaGoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TeaGoDatabase::class.java,
                    "teago.db",
                ).build().also { instance = it }
            }
        }
    }
}
