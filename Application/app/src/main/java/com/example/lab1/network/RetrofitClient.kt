package com.example.lab1.network

import android.content.Context
import com.example.lab1.utils.SessionManager
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

// [Networking 8] Az explicitNulls beállítás kísérleti API, ezért kell az engedélyezés.
@OptIn(ExperimentalSerializationApi::class)
object RetrofitClient {

    // 10.0.2.2 is the emulator's alias for the host machine's localhost.
    // Physical device: http://<your-computer-LAN-IP>:8080/
    // [Networking 9] A backend címe: emulátoron 10.0.2.2:8080 (a gép localhost-ja); fizikai telefonnál a gép LAN
    //     IP-je. Végén / kell.
    const val BASE_URL = "http://10.0.2.2:8080/"

    @Volatile
    // [Networking 10] Az alkalmazás Context-je az interceptor számára (a tokenhez).
    private var appContext: Context? = null

    // [Networking 11] Egyszeri inicializálás az Activity-ből.
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    // [Networking 12] JSON beállítások: ismeretlen mezők figyelmen kívül, null mezők kihagyása, alapértékek is
    //     kimennek (encodeDefaults).
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true // a is_custom, repeatDays stb. alapértékeket is el kell küldeni
    }

    // Minden kéréshez hozzáadja a mentett access tokent
    // (ha a kérésnek már van Authorization fejléce, pl. a refresh hívásnál, azt nem írja felül)
    // [Auto Login 7] Ha a kérésnek már van Authorization fejléce (mint a refresh hívásnál), az interceptor nem
    //     írja felül, így a lejárt access token nem kerül a refresh kérésbe.
    // [Networking 13] Minden kéréshez hozzáadja a mentett access tokent (Authorization: Bearer ...), hacsak a
    //     kérésnek nincs már saját fejléce.
    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = appContext?.let { SessionManager.getInstance(it).accessToken }
        val request = if (token.isNullOrBlank() || original.header("Authorization") != null) {
            original
        } else {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        chain.proceed(request)
    }

    // [Networking 14] A közös HTTP kliens: auth interceptor, naplózó interceptor (Logcat, okhttp.OkHttpClient
    //     címke) és időtúllépések.
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
        )
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // [Networking 15] A Retrofit példány: alap URL, a kliens és a kotlinx.serialization JSON konverter. Lazy: első
    //     használatkor épül fel.
    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    // [Networking 16] Az auth végpontok (belépés, regisztráció, refresh, kijelentkezés, jelszó-visszaállítás).
    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    // [Networking 17] A habit, schedule, progress és profil végpontok.
    val apiService: ApiService by lazy { retrofit.create(ApiService::class.java) }
}
