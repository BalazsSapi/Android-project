package com.example.lab1.network

import com.example.lab1.network.models.LoginRequest
import com.example.lab1.network.models.LoginResponse
import com.example.lab1.network.models.ResetPasswordRequest
import com.example.lab1.network.models.TokensDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

// [Networking 18] Az auth végpontok Retrofit leírása: a függvényekből generál a Retrofit HTTP hívásokat. A
//     suspend + Response lehetővé teszi a státuszkód vizsgálatát.
interface AuthApi {

    // [Login 19] ENDPOINT: POST /auth/local/signin. Body: {email, password}. Válasz: {message, user, tokens}.
    @POST("auth/local/signin")
    suspend fun signIn(@Body body: LoginRequest): Response<LoginResponse>

    // [Register 19] ENDPOINT: POST /auth/local/signup (multipart/form-data): username, email, password, opcionális
    //     profileImage fájl. Válasz: {message, user, tokens}.
    @Multipart
    @POST("auth/local/signup")
    suspend fun signUp(
        @Part("username") username: RequestBody,
        @Part("email") email: RequestBody,
        @Part("password") password: RequestBody,
        @Part profileImage: MultipartBody.Part? // optional file
    ): Response<LoginResponse>

    // A refresh tokent kézzel adjuk át ("Bearer <refreshToken>"), az interceptor ilyenkor nem írja felül
    // [Auto Login 6] ENDPOINT: POST /auth/local/refresh. Az Authorization fejlécet kézzel adjuk meg (refresh
    //     token). Válasz: {accessToken, refreshToken}.
    @POST("auth/local/refresh")
    suspend fun refresh(@Header("Authorization") authorization: String): Response<TokensDto>

    // [Logout 7] ENDPOINT: POST /auth/local/logout. Az access token az interceptoron keresztül megy.
    @POST("auth/local/logout")
    suspend fun logout(): Response<Unit>

    // [Reset Password 10] ENDPOINT: POST /auth/reset-password-via-email. Body: {email}. A backend új jelszót
    //     generál és a Mailjet-en keresztül emailben elküldi.
    @POST("auth/reset-password-via-email")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): Response<Unit>
}
