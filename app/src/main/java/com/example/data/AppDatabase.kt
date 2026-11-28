package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    DownloadTaskEntity::class,
    DownloadSegmentEntity::class,
    TorrentFileEntity::class,
    AppSettingsEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
@TypeConverters(DownloadConverters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun downloadDao(): DownloadDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("UPDATE app_settings SET pauseOnMetered = 0")
        }
      }

    fun getInstance(context: Context): AppDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
              context.applicationContext,
              AppDatabase::class.java,
              "iget.db",
            )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
  }
}
