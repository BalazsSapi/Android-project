package com.example.lab1.utils

import android.content.Context

// [Session 1] A bejelentkezett felhasználó adatainak tárolója (SharedPreferences): tokenek, user id, email,
//     név. Singleton, bárhonnan elérhető.
class SessionManager private constructor(context: Context) {

    // [Session 2] A privát SharedPreferences fájl (login_session); az applicationContext elkerüli a
    //     memóriaszivárgást.
    private val prefs = context.applicationContext
        .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // [Login 26] Az összes session adat (tokenek, user id, email, név) elmentése SharedPreferences-be.
    fun saveSession(
        accessToken: String?,
        refreshToken: String?,
        userId: Long?,
        email: String?,
        username: String?
    ) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putLong(KEY_USER_ID, userId ?: NO_USER)
            putString(KEY_EMAIL, email)
            putString(KEY_USERNAME, username)
        }.apply()
    }

    // Token frissítés (refresh) után: a felhasználó adatait nem érinti
    // [Auto Login 9] Csak a két tokent írja felül a SharedPreferences-ben.
    fun updateTokens(accessToken: String?, refreshToken: String?) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
        }.apply()
    }

    // Profil frissítés után: csak a megadott (nem null) értékeket írja felül
    // [Profile 15] Csak a megadott (nem null) értékeket írja felül.
    fun updateUser(email: String?, username: String?) {
        prefs.edit().apply {
            if (email != null) putString(KEY_EMAIL, email)
            if (username != null) putString(KEY_USERNAME, username)
        }.apply()
    }

    // [Logout 9] Minden mentett session adat törlése a SharedPreferences-ből.
    fun clear() = prefs.edit().clear().apply()

    // [Session 3] Az access token: minden védett kéréshez ez kell.
    val accessToken: String? get() = prefs.getString(KEY_ACCESS_TOKEN, null)
    // [Auto Login 3] A mentett refresh token olvasása SharedPreferences-ből: ezzel kérünk új tokent.
    val refreshToken: String? get() = prefs.getString(KEY_REFRESH_TOKEN, null)
    // [Session 4] A felhasználó azonosítója (-1, ha nincs).
    val userId: Long get() = prefs.getLong(KEY_USER_ID, NO_USER)
    // [Session 5] A mentett email.
    val email: String? get() = prefs.getString(KEY_EMAIL, null)
    // [Session 6] A mentett felhasználónév.
    val username: String? get() = prefs.getString(KEY_USERNAME, null)
    // [Session 7] Be van-e jelentkezve: akkor igaz, ha van access token. Ez dönti el az auto-login kezdő
    //     képernyőt.
    val isLoggedIn: Boolean get() = !accessToken.isNullOrEmpty()

    // [Session 8] A kulcsok és a singleton példány tárolása.
    companion object {
        private const val PREF_NAME = "login_session"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_USERNAME = "username"
        private const val NO_USER = -1L

        @Volatile
        private var instance: SessionManager? = null

        // [Session 9] Szálbiztos singleton (double-checked locking): mindenhol ugyanaz a példány.
        fun getInstance(context: Context): SessionManager =
            instance ?: synchronized(this) {
                instance ?: SessionManager(context).also { instance = it }
            }
    }
}
