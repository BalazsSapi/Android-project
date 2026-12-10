package com.example.lab1.network

import com.example.lab1.network.models.ApiError
import retrofit2.Response

// [Networking 20] Sikeres válaszból a body, hibásból olvasható üzenetű kivétel; a repository runCatching-je
//     Result.failure-ré alakítja.
internal fun <T> Response<T>.bodyOrThrow(fallbackMessage: String): T {
    if (isSuccessful) {
        return body() ?: error("Empty response from server")
    }
    error(parseErrorMessage(this, fallbackMessage))
}

// Olyan hívásokhoz, ahol nincs (vagy nem kell) válasz-body: pl. 204-es DELETE, logout
// [Delete Schedule 8] Csak a sikert ellenőrzi, törzs nélkül (204-nél a Retrofit body-ja null, ezért nem
//     használható a bodyOrThrow).
internal fun Response<*>.requireSuccess(fallbackMessage: String) {
    if (!isSuccessful) {
        error(parseErrorMessage(this, fallbackMessage))
    }
}

// [Networking 21] A hibaválasz ApiError.message mezőjét keresi; ha nincs, a HTTP státuszüzenetet vagy a kódot
//     adja.
private fun parseErrorMessage(response: Response<*>, fallbackMessage: String): String {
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
    return if (message.isBlank()) "$fallbackMessage (${response.code()})" else message
}
