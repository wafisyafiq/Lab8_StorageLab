package com.example.storagelab

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Student::class, Course::class, Note::class], version = 3, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun students(): StudentDao
    abstract fun courses(): CourseDao
    abstract fun notes(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDb? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN phone TEXT")
                db.execSQL("ALTER TABLE courses ADD COLUMN lecturer TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS notes (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "title TEXT NOT NULL, " +
                            "body TEXT NOT NULL, " +
                            "createdAt INTEGER NOT NULL, " +
                            "attachmentPath TEXT)"
                )
            }
        }

        fun get(ctx: Context): AppDb = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext,
                AppDb::class.java,
                "room_school.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
                .also { INSTANCE = it }
        }
    }
}