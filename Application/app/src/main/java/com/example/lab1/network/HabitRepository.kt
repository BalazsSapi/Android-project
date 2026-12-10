package com.example.lab1.network

import com.example.lab1.network.models.CreateHabitRequest
import com.example.lab1.network.models.HabitCategory
import com.example.lab1.network.models.HabitResponse

// [Networking 24] A habit hívások repository-ja: kategóriák, habitek, létrehozás.
class HabitRepository(
    private val api: ApiService = RetrofitClient.apiService
) {

    // [Add Habit 8] A habit kategóriák lekérése.
    suspend fun getCategories(): Result<List<HabitCategory>> = runCatching {
        api.getHabitCategories().bodyOrThrow("Failed to load habit categories")
    }

    // [Home Screen 8] Az összes habit lekérése.
    suspend fun getHabits(): Result<List<HabitResponse>> = runCatching {
        api.getHabits().bodyOrThrow("Failed to load habits")
    }

    // [Profile 12] Egy felhasználó habitjei.
    suspend fun getHabitsByUser(userId: Long): Result<List<HabitResponse>> = runCatching {
        api.getHabitsByUser(userId).bodyOrThrow("Failed to load habits")
    }

    // [Add Habit 18] CreateHabitRequest összeállítása; az üres leírás null-ként megy.
    suspend fun createHabit(
        name: String,
        description: String,
        categoryId: Long,
        goal: String
    ): Result<HabitResponse> = runCatching {
        api.createHabit(
            CreateHabitRequest(
                name = name,
                description = description.ifBlank { null },
                categoryId = categoryId,
                goal = goal
            )
        ).bodyOrThrow("Failed to create habit")
    }
}
