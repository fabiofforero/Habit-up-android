package com.habitup.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.YearMonth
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
        val values = ContentValues().apply {
            put(COLUMN_HABIT_NAME, name)
            put(COLUMN_HABIT_CATEGORY, category)
            put(COLUMN_HABIT_CREATED_AT, today())
        }
        return writableDatabase.insert(TABLE_HABITS, null, values)
    }

    fun updateHabit(id: Int, name: String, category: String): Int {
        val values = ContentValues().apply {
            put(COLUMN_HABIT_NAME, name)
            put(COLUMN_HABIT_CATEGORY, category)
        }
        return writableDatabase.update(
            TABLE_HABITS,
            values,
            "$COLUMN_HABIT_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteHabit(id: Int) {
        val db = writableDatabase
        db.delete(TABLE_HABIT_LOGS, "$COLUMN_LOG_HABIT_ID = ?", arrayOf(id.toString()))
        db.delete(TABLE_HABITS, "$COLUMN_HABIT_ID = ?", arrayOf(id.toString()))
    }

    fun setHabitCompletedForToday(habitId: Int, completed: Boolean) {
        setHabitCompletedForDate(habitId = habitId, date = today(), completed = completed)
    }

    fun setHabitCompletedForDate(habitId: Int, date: String, completed: Boolean) {
        val values = ContentValues().apply {
            put(COLUMN_LOG_HABIT_ID, habitId)
            put(COLUMN_LOG_DATE, date)
            put(COLUMN_LOG_COMPLETED, if (completed) 1 else 0)
        }

        writableDatabase.insertWithOnConflict(
            TABLE_HABIT_LOGS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllHabits(): List<Habit> {
        val habits = mutableListOf<Habit>()
        val cursor = readableDatabase.rawQuery(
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

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    val id = it.getInt(it.getColumnIndexOrThrow(COLUMN_HABIT_ID))
                    val name = it.getString(it.getColumnIndexOrThrow(COLUMN_HABIT_NAME))
                    val category = it.getString(it.getColumnIndexOrThrow(COLUMN_HABIT_CATEGORY)) ?: ""
                    val createdAt = it.getString(it.getColumnIndexOrThrow(COLUMN_HABIT_CREATED_AT))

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
                } while (it.moveToNext())
            }
        }

        return habits
    }

    fun getCategories(): List<String> {
        val categories = mutableListOf<String>()
        val cursor = readableDatabase.rawQuery(
            """
            SELECT DISTINCT $COLUMN_HABIT_CATEGORY
            FROM $TABLE_HABITS
            WHERE TRIM($COLUMN_HABIT_CATEGORY) != ''
            ORDER BY $COLUMN_HABIT_CATEGORY ASC
            """.trimIndent(),
            null
        )

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    categories.add(it.getString(it.getColumnIndexOrThrow(COLUMN_HABIT_CATEGORY)))
                } while (it.moveToNext())
            }
        }

        return categories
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

        val now = LocalDate.now()
        val weekStart = now.minusDays(6)
        val monthStart = now.withDayOfMonth(1)

        return GeneralStats(
            totalHabits = totalHabits,
            completedToday = completedToday,
            bestStreak = bestStreak,
            averageCompletion = averageCompletion,
            weeklyCompletion = getCompletionPercentageBetween(weekStart, now),
            monthlyCompletion = getCompletionPercentageBetween(monthStart, now)
        )
    }

    fun getMonthlyLogsForHabit(habitId: Int, yearMonth: YearMonth): Map<String, Boolean> {
        val startDate = yearMonth.atDay(1).toString()
        val endDate = yearMonth.atEndOfMonth().toString()
        val result = mutableMapOf<String, Boolean>()

        val cursor = readableDatabase.rawQuery(
            """
            SELECT $COLUMN_LOG_DATE, $COLUMN_LOG_COMPLETED
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ?
              AND $COLUMN_LOG_DATE BETWEEN ? AND ?
            ORDER BY $COLUMN_LOG_DATE ASC
            """.trimIndent(),
            arrayOf(habitId.toString(), startDate, endDate)
        )

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    val date = it.getString(it.getColumnIndexOrThrow(COLUMN_LOG_DATE))
                    val completed = it.getInt(it.getColumnIndexOrThrow(COLUMN_LOG_COMPLETED)) == 1
                    result[date] = completed
                } while (it.moveToNext())
            }
        }

        return result
    }

    private fun isHabitCompletedToday(habitId: Int): Boolean {
        return getHabitLogStatus(habitId, today()) == true
    }

    fun getHabitLogStatus(habitId: Int, date: String): Boolean? {
        val cursor = readableDatabase.rawQuery(
            """
            SELECT $COLUMN_LOG_COMPLETED
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ? AND $COLUMN_LOG_DATE = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(habitId.toString(), date)
        )

        cursor.use {
            return if (it.moveToFirst()) {
                it.getInt(it.getColumnIndexOrThrow(COLUMN_LOG_COMPLETED)) == 1
            } else {
                null
            }
        }
    }

    private fun getCurrentStreak(habitId: Int): Int {
        val completedDates = mutableSetOf<String>()
        val cursor = readableDatabase.rawQuery(
            """
            SELECT $COLUMN_LOG_DATE
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ? AND $COLUMN_LOG_COMPLETED = 1
            """.trimIndent(),
            arrayOf(habitId.toString())
        )

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    completedDates.add(it.getString(it.getColumnIndexOrThrow(COLUMN_LOG_DATE)))
                } while (it.moveToNext())
            }
        }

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

        val cursor = readableDatabase.rawQuery(
            """
            SELECT COUNT(*) AS total_completed
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ? AND $COLUMN_LOG_COMPLETED = 1
            """.trimIndent(),
            arrayOf(habitId.toString())
        )

        val completedDays = cursor.use {
            if (it.moveToFirst()) {
                it.getInt(it.getColumnIndexOrThrow("total_completed"))
            } else {
                0
            }
        }

        return ((completedDays.toDouble() / totalDays.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    private fun getCompletionPercentageBetween(start: LocalDate, end: LocalDate): Int {
        val habits = getHabitCreationDates()
        if (habits.isEmpty()) return 0

        var possibleDays = 0
        var completedDays = 0

        habits.forEach { (habitId, createdAt) ->
            val habitStart = maxOf(start, LocalDate.parse(createdAt))
            if (!habitStart.isAfter(end)) {
                possibleDays += ChronoUnit.DAYS.between(habitStart, end).toInt() + 1
                completedDays += countCompletedBetween(habitId, habitStart, end)
            }
        }

        if (possibleDays <= 0) return 0
        return ((completedDays.toDouble() / possibleDays.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    private fun getHabitCreationDates(): List<Pair<Int, String>> {
        val result = mutableListOf<Pair<Int, String>>()
        val cursor = readableDatabase.rawQuery(
            """
            SELECT $COLUMN_HABIT_ID, $COLUMN_HABIT_CREATED_AT
            FROM $TABLE_HABITS
            """.trimIndent(),
            null
        )

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    result.add(
                        it.getInt(it.getColumnIndexOrThrow(COLUMN_HABIT_ID)) to
                            it.getString(it.getColumnIndexOrThrow(COLUMN_HABIT_CREATED_AT))
                    )
                } while (it.moveToNext())
            }
        }

        return result
    }

    private fun countCompletedBetween(habitId: Int, start: LocalDate, end: LocalDate): Int {
        val cursor = readableDatabase.rawQuery(
            """
            SELECT COUNT(*) AS completed
            FROM $TABLE_HABIT_LOGS
            WHERE $COLUMN_LOG_HABIT_ID = ?
              AND $COLUMN_LOG_COMPLETED = 1
              AND $COLUMN_LOG_DATE BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(habitId.toString(), start.toString(), end.toString())
        )

        cursor.use {
            return if (it.moveToFirst()) {
                it.getInt(it.getColumnIndexOrThrow("completed"))
            } else {
                0
            }
        }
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
