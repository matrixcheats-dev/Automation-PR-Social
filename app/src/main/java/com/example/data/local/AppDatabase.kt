package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        InstagramAccount::class,
        TaskRecord::class,
        EvidenceRecord::class,
        ActivityLog::class,
        AppSettings::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(PrSocialTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun prSocialDao(): PrSocialDao

    companion object {
        const val DATABASE_NAME = "pr_social_assistant.db"

        /**
         * Placeholder explicit migration contract demonstrating safe non-destructive schema
         * evolution whenever schema version increments in future releases.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Future schema changes belong here without fallbackToDestructiveMigration().
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
