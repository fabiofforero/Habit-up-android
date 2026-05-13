package com.habitup.data

data class Habit(
    val id: Int = 0,
    val name: String,
    val category: String = "",
    val createdAt: String,
    val completedToday: Boolean = false,
    val currentStreak: Int = 0,
    val completionPercentage: Int = 0
)