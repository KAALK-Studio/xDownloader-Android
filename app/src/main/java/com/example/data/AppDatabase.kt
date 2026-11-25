package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [
    DownloadTaskEntity::class,
    DownloadSegmentEntity::class,
    TorrentFileEntity::class,
    AppSettingsEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(DownloadConverters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun downloadDao(): DownloadDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
              context.applicationContext,
              AppDatabase::class.java,
              "mies_fetch.db",
            ).build().also { instance = it }
        }
  }
}
