package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    GameEntryEntity::class,
    TouchProfileEntity::class,
    MacroEntity::class,
    MacroStepEntity::class
  ],
  version = 3,
  exportSchema = false
)
abstract class ZayonDatabase : RoomDatabase() {
  abstract fun gameSpaceDao(): GameSpaceDao

  companion object {
    @Volatile private var INSTANCE: ZayonDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `macros` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `name` TEXT NOT NULL,
              `targetPackageName` TEXT,
              `repeatCount` INTEGER NOT NULL,
              `speedMultiplier` REAL NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `macro_steps` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `macroId` INTEGER NOT NULL,
              `stepOrder` INTEGER NOT NULL,
              `actionType` TEXT NOT NULL,
              `startXRatio` REAL NOT NULL,
              `startYRatio` REAL NOT NULL,
              `endXRatio` REAL NOT NULL,
              `endYRatio` REAL NOT NULL,
              `durationMs` INTEGER NOT NULL,
              `delayAfterMs` INTEGER NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `games` ADD COLUMN `graphicsPreset` TEXT NOT NULL DEFAULT 'BALANCED'"
          )
          db.execSQL(
            "ALTER TABLE `games` ADD COLUMN `aimAssistEnabled` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `games` ADD COLUMN `aimSensitivityBoost` REAL NOT NULL DEFAULT 1.0"
          )
        }
      }

    fun getInstance(context: Context): ZayonDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                ZayonDatabase::class.java,
                "zayon_space.db"
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
