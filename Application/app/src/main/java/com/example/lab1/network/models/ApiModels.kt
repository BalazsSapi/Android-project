package com.example.lab1.network.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** What we send to /auth/local/signin */
// [Login 20] A küldött JSON: email + jelszó. A @Serializable miatt a kotlinx.serialization automatikusan JSON-
//     né alakítja.
@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

/** What the backend returns for login and signup */
// [Login 22] A szerver válasza belépésnél és regisztrációnál: üzenet, felhasználó és tokenek. Az
//     accessToken/refreshToken tulajdonságok a beágyazott tokens-ből olvasnak.
@Serializable
data class LoginResponse(
    val message: String? = null,
    val user: UserDto? = null,
    val tokens: TokensDto? = null
) {
    val accessToken: String? get() = tokens?.accessToken
    val refreshToken: String? get() = tokens?.refreshToken
}

// [Models 1] A két token: accessToken (rövid életű) és refreshToken (új tokenek kéréséhez).
@Serializable
data class TokensDto(
    val accessToken: String? = null,
    val refreshToken: String? = null
)

// [Models 2] A felhasználó a válaszban: id, email, beágyazott profil. A @SerialName köti a snake_case JSON
//     kulcsot a Kotlin névhez.
@Serializable
data class UserDto(
    val id: Long? = null,
    val email: String? = null,
    @SerialName("auth_provider") val authProvider: String? = null,
    val profile: ProfileDto? = null
)

// [Models 3] A profil adatai: név, leírás, profilkép (URL vagy base64) és időbélyegek. Minden mezőnek van
//     alapértéke, hogy ismeretlen séma ne törje el a feldolgozást.
@Serializable
data class ProfileDto(
    val id: Long? = null,
    val email: String? = null,
    val username: String? = null,
    val description: String? = null,
    val profileImageUrl: String? = null,
    val profileImageBase64: String? = null,
    val coverImageUrl: String? = null,
    val fcmToken: String? = null,
    val preferences: JsonObject? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

// [Models 4] A szerver hibaválasza: statusCode, message, error; ebből készül az olvasható hibaüzenet.
@Serializable
data class ApiError(
    val statusCode: Int? = null,
    val message: String? = null,
    val error: String? = null
)
