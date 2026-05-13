package com.habitup.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_HABITS (
                $COLUMN_HABIT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_HABIT_NAME TEXT NOT NULL,
                $COLUMN_HABIT_CATEGORY TEXT,
                $COLUMN_HABIT_CREATED_AT TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_HABIT_LOGS (
                $COLUMN_LOG_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_LOG_HABIT_ID INTEGER NOT NULL,
                $COLUMN_LOG_DATE TEXT NOT NULL,
                $COLUMN_LOG_COMPLETED INTEGER NOT NULL DEFAULT 0,
                UNIQUE($COLUMN_LOG_HABIT_ID, $COLUMN_LOG_DATE)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_HABIT_LOGS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_HABITS")
        onCreate(db)
    }

    fun insertHabit(name: String, category: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_HABIT_NAME, name)
            put(COLUMN_HABIT_CATEGORY, category)
            put(COLUMN_HABIT_CREATED_AT, today())
        }
        return db.insert(TABLE_HABITS, null, values)
    }

    fun updateHabit(id: Int, name: String, category: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_HABIT_NAME, name)
            put(COLUMN_HABIT_CATEGORY, category)
        }
        return db.update(
            TABLE_HABITS,
            values,
            "$COLUMN_HABIT_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteHabit(id: Int) {
        val db = writableDatabase
        db.delete(
            TABLE_HABIT_LOGS,
            "$COLUMN_LOG_HABIT_ID = ?",
            arrayOf(id.toString())
        )
        db.delete(
            TABLE_HABITS,
            "$COLUMN_HABIT_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun setHabitCompletedForToday(habitId: Int, completed: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_LOG_HABIT_ID, habitId)
            put(COLUMN_LOG_DATE, today())
            put(COLUMN_LOG_COMPLETED, if (completed) 1 else 0)
        }

        db.insertWithOnConflict(
            TABLE_HABIT_LOGS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllHabits(): List<Habit> {
        val habits = mutableListOf<Habit>()
        val db = readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT
                $COLUMN_HABIT_ID,
                $COLUMN_HABIT_NAME,
                $COLUMN_HABIT_CATEGORY,
                $COLUMN_HABIT_CREATED_AT
            FROM $TABLE_HABITS
            ORDER BY $COLUMN_HABIT_ID DESC
            """.trimIndent(),
            null
        )

        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_HABIT_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_NAME))
                val category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_CATEGORY)) ?: ""
                val createdAt = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_HABIT_CREATED_AT))

                habits.add(
                    Habit(
                        id = id,
                        name = name,
                        category = category,
                        createdAt = createdAt,
                        completedToday = isHabitCompletedToday(id),
                        currentStreak = getCurrentStreak(id),
                        completionPercentage = getCompletionPercentage(id, createdAt)
                    )
                )
            } while (cursor.moveToNext())
        }

        cursor.close()
        return habits
    }

    fun getGeneralStats(): GeneralStats {
        val habits = getAllHabits()
        val totalHabits = habits.size
        val completedToday = habits.count { it.completedToday }
        val bestStreak = habits.maxOfOrNull { it.currentStreak } ?: 0
        val averageCompletion = if (habits.isNotEmpty()) {
            habits.map { it.completionPercentage }.average().toInt()
        } else {
            0
        }

        return GeneralStats(
            totalHabits = totalHabits,
            completedToday = completedToday,
            bestStreak = bestStreak,
            averageCompletion = averageCompletion
        )
    }

    private fun isHabitCompletedToday(habitId: Int): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT $COLUMN_LOG_COMPLETED
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ? AND $COLUMN_LOG_DATE = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(habitId.toString(), today())
        )

        val result = if (cursor.moveToFirst()) {
            cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_LOG_COMPLETED)) == 1
        } else {
            false
        }

        cursor.close()
        return result
    }

    private fun getCurrentStreak(habitId: Int): Int {
        val db = readableDatabase
        val completedDates = mutableSetOf<String>()

        val cursor = db.rawQuery(
            """
            SELECT $COLUMN_LOG_DATE
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ? AND $COLUMN_LOG_COMPLETED = 1
            """.trimIndent(),
            arrayOf(habitId.toString())
        )

        if (cursor.moveToFirst()) {
            do {
                completedDates.add(
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOG_DATE))
                )
            } while (cursor.moveToNext())
        }

        cursor.close()

        var streak = 0
        var date = LocalDate.now()

        while (completedDates.contains(date.toString())) {
            streak++
            date = date.minusDays(1)
        }

        return streak
    }

    private fun getCompletionPercentage(habitId: Int, createdAt: String): Int {
        val createdDate = LocalDate.parse(createdAt)
        val todayDate = LocalDate.now()
        val totalDays = ChronoUnit.DAYS.between(createdDate, todayDate).toInt() + 1

        if (totalDays <= 0) return 0

        val db = readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT COUNT(*) AS total_completed
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ? AND $COLUMN_LOG_COMPLETED = 1
            """.trimIndent(),
            arrayOf(habitId.toString())
        )

        val completedDays = if (cursor.moveToFirst()) {
            cursor.getInt(cursor.getColumnIndexOrThrow("total_completed"))
        } else {
            0
        }

        cursor.close()

        return ((completedDays.toDouble() / totalDays.toDouble()) * 100.0).toInt()
    }

    private fun today(): String = LocalDate.now().toString()

    companion object {
        private const val DATABASE_NAME = "habitup.db"
        private const val DATABASE_VERSION = 3

        private const val TABLE_HABITS = "habits"
        private const val COLUMN_HABIT_ID = "id"
        private const val COLUMN_HABIT_NAME = "name"
        private const val COLUMN_HABIT_CATEGORY = "category"
        private const val COLUMN_HABIT_CREATED_AT = "created_at"

        private const val TABLE_HABIT_LOGS = "habit_logs"
        private const val COLUMN_LOG_ID = "id"
        private const val COLUMN_LOG_HABIT_ID = "habit_id"
        private const val COLUMN_LOG_DATE = "log_date"
        private const val COLUMN_LOG_COMPLETED = "completed"
    }
}