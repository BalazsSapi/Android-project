package com.example.lab1.network

import com.example.lab1.network.models.ProfileDto
import com.example.lab1.network.models.UpdateProfileRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

// [Networking 26] A profil hívások repository-ja: lekérés, módosítás, képfeltöltés.
class ProfileRepository(
    private val api: ApiService = RetrofitClient.apiService
) {

    // [Profile 9] A saját profil lekérése.
    suspend fun getProfile(): Result<ProfileDto> = runCatching {
        api.getProfile().bodyOrThrow("Failed to load profile")
    }

    // [Edit Profile 14] Az új felhasználónév elküldése.
    suspend fun updateProfile(username: String): Result<ProfileDto> = runCatching {
        api.updateProfile(UpdateProfileRequest(username = username))
            .bodyOrThrow("Failed to update profile")
    }

    // [Edit Profile 23] A fájl multipart részként (profileImage) a valódi MIME típussal.
    suspend fun uploadProfileImage(file: File, mimeType: String): Result<ProfileDto> = runCatching {
        val part = MultipartBody.Part.createFormData(
            "profileImage",
            file.name,
            file.asRequestBody(mimeType.toMediaType())
        )
        api.uploadProfileImage(part).bodyOrThrow("Failed to upload photo")
    }
}
