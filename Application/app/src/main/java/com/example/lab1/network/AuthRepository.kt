package com.example.lab1.network

import com.example.lab1.network.models.ApiError
import com.example.lab1.network.models.LoginRequest
import com.example.lab1.network.models.LoginResponse
import com.example.lab1.network.models.ResetPasswordRequest
import com.example.lab1.network.models.TokensDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File

// [Networking 22] Az auth hívások repository-ja: a nyers Response-t Result<T>-vé alakítja, így a ViewModel-nek
//     nem kell try/catch.
class AuthRepository(
    private val api: AuthApi = RetrofitClient.authApi
) {

    // [Login 18] Összeállítja a LoginRequest-et, hívja az API-t, a választ a requireBody Result-tá alakítja (siker
    //     vagy olvasható hibaüzenet).
    suspend fun login(email: String, password: String): Result<LoginResponse> = runCatching {
        val response = api.signIn(LoginRequest(email = email, password = password))
        response.requireBody("Login failed")
    }

    // [Register 18] A mezők text/plain RequestBody-vá alakulnak, a profilkép (opcionális) fájl-részként megy.
    //     Multipart kérés.
    suspend fun register(
        username: String,
        email: String,
        password: String,
        profileImage: File? = null
    ): Result<LoginResponse> = runCatching {
        val textType = "text/plain".toMediaType()
        val imagePart = profileImage?.let {
            MultipartBody.Part.createFormData(
                "profileImage",
                it.name,
                it.asRequestBody("image/*".toMediaType())
            )
        }
        val response = api.signUp(
            username = username.toRequestBody(textType),
            email = email.toRequestBody(textType),
            password = password.toRequestBody(textType),
            profileImage = imagePart
        )
        response.requireBody("Registration failed")
    }

    // Új access + refresh token kérése a mentett refresh tokennel (auto-login a splash alatt)
    // [Auto Login 5] A refresh tokent Bearer <token> formában tesszük az Authorization fejlécbe. A bodyOrThrow
    //     hibás válaszból kivételt dob, a runCatching Result-ba csomagolja.
    suspend fun refreshTokens(refreshToken: String): Result<TokensDto> = runCatching {
        api.refresh("Bearer $refreshToken").bodyOrThrow("Token refresh failed")
    }

    // [Reset Password 9] Elküldi az emailt; a válasz tartalma nem kell, csak a siker (requireSuccess).
    suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        api.resetPassword(ResetPasswordRequest(email)).requireSuccess("Password reset failed")
    }

    // [Logout 6] Szerveres kijelentkezés; a válasz tartalma nem kell.
    suspend fun logout(): Result<Unit> = runCatching {
        api.logout().requireSuccess("Logout failed")
    }

    // [Login 21] Sikeres válasznál a body, különben a szerver hibaüzenete (ApiError.message) kivételként, amit a
    //     runCatching Result.failure-ré alakít.
    private fun Response<LoginResponse>.requireBody(fallback: String): LoginResponse {
        if (isSuccessful) {
            return body() ?: error("Empty response from server")
        }
        error(parseErrorMessage(this, fallback))
    }

    // [Networking 23] Hibaüzenet kinyerése a hibás válaszból (a belépéshez és regisztrációhoz).
    private fun parseErrorMessage(response: Response<*>, fallback: String): String {
        val raw = response.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            val parsed = try {
                RetrofitClient.json.decodeFromString(ApiError.serializer(), raw)
            } catch (e: Exception) {
                null
            }
            parsed?.message?.let { return it }
        }
        val message = response.message()
        if (message.isBlank()) {
            return "$fallback (${response.code()})"
        }
        return message
    }
}
