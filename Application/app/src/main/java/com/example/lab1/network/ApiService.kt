package com.example.lab1.network

import com.example.lab1.network.models.CreateCustomScheduleRequest
import com.example.lab1.network.models.CreateHabitRequest
import com.example.lab1.network.models.CreateProgressRequest
import com.example.lab1.network.models.CreateRecurringScheduleRequest
import com.example.lab1.network.models.CreateWeekdayScheduleRequest
import com.example.lab1.network.models.HabitCategory
import com.example.lab1.network.models.HabitResponse
import com.example.lab1.network.models.ProfileDto
import com.example.lab1.network.models.ProgressResponseDto
import com.example.lab1.network.models.ScheduleResponse
import com.example.lab1.network.models.UpdateProfileRequest
import com.example.lab1.network.models.UpdateScheduleRequest
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

// [Networking 19] A habit, schedule, progress és profil végpontok Retrofit leírása.
interface ApiService {

    // [Add Habit 9] ENDPOINT: GET /habit/categories. A 7 kategória: id, név, iconUrl.
    @GET("habit/categories")
    suspend fun getHabitCategories(): Response<List<HabitCategory>>

    // [Home Screen 9] ENDPOINT: GET /habit. A bejelentkezett felhasználó összes habitje.
    @GET("habit")
    suspend fun getHabits(): Response<List<HabitResponse>>

    // [Add Habit 19] ENDPOINT: POST /habit. Body: {name, description?, categoryId, goal}. Válasz: az új habit.
    @POST("habit")
    suspend fun createHabit(@Body body: CreateHabitRequest): Response<HabitResponse>

    // [Profile 13] ENDPOINT: GET /habit/user/{userId}. A felhasználó habitjeinek listája.
    @GET("habit/user/{userId}")
    suspend fun getHabitsByUser(@Path("userId") userId: Long): Response<List<HabitResponse>>

    // [Home Screen 12] ENDPOINT: GET /schedule/day?date=YYYY-MM-DD. A megadott nap schedule-jai, beágyazott
    //     habittel.
    @GET("schedule/day")
    suspend fun getScheduleByDay(@Query("date") date: String): Response<List<ScheduleResponse>>

    // [Schedule Details 10] ENDPOINT: GET /schedule/{id}. Válasz: schedule habittel, résztvevőkkel és a haladás-
    //     bejegyzésekkel (progress).
    @GET("schedule/{id}")
    suspend fun getScheduleById(@Path("id") id: Long): Response<ScheduleResponse>

    // [Edit Notes 7] ENDPOINT: PATCH /schedule/{id}. Csak a megadott mezők módosulnak. Válasz: a frissített
    //     schedule.
    @PATCH("schedule/{id}")
    suspend fun updateSchedule(
        @Path("id") id: Long,
        @Body body: UpdateScheduleRequest
    ): Response<ScheduleResponse>

    // [Delete Schedule 7] ENDPOINT: DELETE /schedule/{id}. Válasz: 204 No Content.
    @DELETE("schedule/{id}")
    suspend fun deleteSchedule(@Path("id") id: Long): Response<Unit>

    // [Create Schedule 41] ENDPOINT: POST /schedule/recurring. Body: {habitId, start_time, repeatPattern,
    //     repeatDays, ...}. Válasz: schedule-ok listája.
    @POST("schedule/recurring")
    suspend fun createRecurringSchedule(
        @Body body: CreateRecurringScheduleRequest
    ): Response<List<ScheduleResponse>>

    // [Create Schedule 38] ENDPOINT: POST /schedule/recurring/weekdays. Body: {habitId, start_time,
    //     daysOfWeek[1..7], numberOfWeeks, ...}. Válasz: schedule-ok listája.
    @POST("schedule/recurring/weekdays")
    suspend fun createWeekdaySchedule(
        @Body body: CreateWeekdayScheduleRequest
    ): Response<List<ScheduleResponse>>

    // [Create Schedule 35] ENDPOINT: POST /schedule/custom. Body: {habitId, date, start_time, end_time,
    //     duration_minutes, ...}. Válasz: egy schedule.
    @POST("schedule/custom")
    suspend fun createCustomSchedule(
        @Body body: CreateCustomScheduleRequest
    ): Response<ScheduleResponse>

    // [Add Progress 7] ENDPOINT: POST /progress. Body: {scheduleId, date, logged_time?, notes?, is_completed}.
    //     Válasz: a bejegyzés.
    @POST("progress")
    suspend fun createProgress(@Body body: CreateProgressRequest): Response<ProgressResponseDto>

    // [Profile 10] ENDPOINT: GET /profile. Válasz: id, email, username, profileImageUrl/Base64, stb.
    @GET("profile")
    suspend fun getProfile(): Response<ProfileDto>

    // [Edit Profile 15] ENDPOINT: PATCH /profile. Body: {username}. Válasz: a frissített profil.
    @PATCH("profile")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): Response<ProfileDto>

    // [Edit Profile 24] ENDPOINT: POST /profile/upload-profile-image (multipart/form-data, profileImage fájl).
    //     Válasz: a frissített profil.
    @Multipart
    @POST("profile/upload-profile-image")
    suspend fun uploadProfileImage(@Part profileImage: MultipartBody.Part): Response<ProfileDto>
}
