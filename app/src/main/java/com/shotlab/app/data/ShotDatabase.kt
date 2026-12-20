package com.shotlab.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ShotEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ShotDatabase : RoomDatabase() {

    abstract fun shotDao(): ShotDao

    companion object {
        private const val DATABASE_NAME = "shotlab_database"

        @Volatile
        private var instance: ShotDatabase? = null

        fun getInstance(context: Context): ShotDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShotDatabase::class.java,
                    DATABASE_NAME
                ).build().also { db ->
                    instance = db
                }
            }
        }
    }
}
