package com.daytogether.app.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProfileEntity::class, EventEntity::class, ChecklistEntity::class, ChecklistItemEntity::class, HolidayEntity::class],
    version = 6,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)]
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun eventDao(): EventDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun checklistItemDao(): ChecklistItemDao
    abstract fun holidayDao(): HolidayDao

    companion object {
        private val migration5To6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add the nullable foreign key in place so the existing task rows stay attached.
                db.execSQL("ALTER TABLE checklists ADD COLUMN eventId INTEGER REFERENCES events(id) ON DELETE SET NULL")
                db.execSQL("CREATE INDEX index_checklists_eventId ON checklists(eventId)")
            }
        }

        internal fun open(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(migration5To6)
                .build()

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: open(context.applicationContext, "daytogether.db").also { instance = it }
        }
    }
}
