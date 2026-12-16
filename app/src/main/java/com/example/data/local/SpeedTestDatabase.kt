package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TestResultEntity::class, CustomServerEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SpeedTestDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao

    companion object {
        @Volatile
        private var INSTANCE: SpeedTestDatabase? = null

        fun getInstance(context: Context): SpeedTestDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpeedTestDatabase::class.java,
                    "speedtest_liquid_glass.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
