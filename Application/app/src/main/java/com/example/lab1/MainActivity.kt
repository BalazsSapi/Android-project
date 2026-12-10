package com.example.lab1

import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.example.lab1.network.AuthRepository
import com.example.lab1.network.RetrofitClient
import com.example.lab1.ui.theme.Lab1Theme
import com.example.lab1.utils.SessionManager
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Manifest.permission.ACCESS_LOCAL_NETWORK csak API 37-es compileSdk-tól létezik
private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

// [Networking 7] Az egyetlen Activity: splash, engedélykérés, auto-login és a Compose UI indítása.
class MainActivity : ComponentActivity() {

    // Az animált splash addig látszik, amíg az auto-login ellenőrzés (és a minimális idő) tart
    // [Splash Screen 7] Compose state: amíg true, az animált splash látszik. Ha false lesz, a Crossfade átvált a
    //     navigációra.
    private var isLoading by mutableStateOf(true)

    // Az animált splash alján megjelenő állapotüzenet
    // [Splash Screen 8] Az animált splash alján látható állapotüzenet; az auto-login eredménye frissíti.
    private var splashMessage by mutableStateOf("Munkamenet ellenőrzése…")

    // [Networking 6] Az engedélykérő indító; elutasításkor figyelmeztető toast.
    private val requestLocalNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(
                    this,
                    "Local network access is required to reach the backend server",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // [App Start 1] Az app indulási sorrendje: installSplashScreen, super.onCreate, RetrofitClient.init,
    //     engedélykérés, töltés indítása (Splash Screen + Auto Login), töltés vége után setContent tartalom
    //     (Crossfade).
    override fun onCreate(savedInstanceState: Bundle?) {
        // 1. Splash screen telepítése (super.onCreate ELŐTT)
        // [Splash Screen 4] installSplashScreen() kötelezően a super.onCreate ELŐTT fut: ez köti be a splash
        //     könyvtárat (API 31 alatt is ugyanúgy néz ki).
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Az első hálózati kérés előtt (az auth interceptor innen éri el a tokent)
        // [Networking 4] Az első hálózati kérés előtt: az auth interceptor ezen keresztül éri el a mentett tokent.
        RetrofitClient.init(applicationContext)

        requestLocalNetworkPermissionIfNeeded()

        // 2. A töltést (minimális idő + auto-login ellenőrzés) az animált Compose splash mutatja,
        // ezért a rendszer splash csak az első képkockáig marad, utána a fade-out animáció váltja át
        // [Splash Screen 5] A rendszer splash csak az első képkockáig marad; a tényleges töltést már az animált
        //     Compose splash mutatja.
        splashScreen.setKeepOnScreenCondition { false }

        // [Splash Screen 9] Csak hidegindításkor fut a töltés; képernyőforgatásnál (újraépülő Activity) nincs új
        //     splash és nincs új token-frissítés.
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                // [Splash Screen 10] Minimális megjelenítési idő (2,8 mp) az auto-login ellenőrzéssel párhuzamosan: az
                //     animáció így mindig végigfut (lásd: Auto Login).
                val minDisplayTime = async { delay(2800L) } // az animációnak végig kell futnia
                autoLogin()
                delay(700L) // az állapotüzenet legyen olvasható
                minDisplayTime.await()
                isLoading = false
            }
        } else {
            // Újraindítás (pl. forgatás): a session már ellenőrizve volt
            isLoading = false
        }

        // 3. Fade-out animáció kilépéskor
        // [Splash Screen 6] Kilépő animáció: a rendszer splash 500 ms alatt elhalványul (alpha 1 -> 0); a végén a
        //     remove() kötelező, különben bent maradna a view-hierarchiában.
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            val view = splashScreenViewProvider.view
            ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).apply {
                duration = 500L
                interpolator = AccelerateDecelerateInterpolator()
                doOnEnd { splashScreenViewProvider.remove() }
            }.start()
        }

        enableEdgeToEdge()
        // [Splash Screen 11] Az UI belépési pontja: a Compose tartalom a Lab1Theme-be csomagolva.
        setContent {
            Lab1Theme {
                // A navigáció az animált splash után indul (crossfade), így a start destination
                // már a friss session alapján dől el
                // [Splash Screen 12] Amíg isLoading igaz: AnimatedSplash, utána 500 ms-os átúsztatással az AppNavGraph. A
                //     navigáció így csak az auto-login után indul, és a kezdő képernyő a friss session alapján dől el.
                Crossfade(
                    targetState = isLoading,
                    animationSpec = tween(500),
                    label = "splashToApp"
                ) { loading ->
                    if (loading) {
                        AnimatedSplash(message = splashMessage)
                    } else {
                        AppNavGraph()
                    }
                }
            }
        }
    }

    // Auto-login: a mentett refresh tokennel új tokeneket kérünk (POST /auth/local/refresh).
    // Ha nincs érvényes session vagy a frissítés sikertelen, a session törlődik, és a Login képernyő jön.
    // [Auto Login 1] Auto-login: ha van mentett session, a refresh tokennel új tokeneket kérünk. Bármilyen hiba
    //     esetén a session törlődik, és a Login képernyő jön.
    private suspend fun autoLogin() {
        val sessionManager = SessionManager.getInstance(applicationContext)
        // [Auto Login 2] Nincs mentett access token: nincs mit ellenőrizni, a felhasználó a Login képernyőre kerül.
        if (!sessionManager.isLoggedIn) {
            splashMessage = "Üdv a Progr3SS-ben!"
            return
        }

        val refreshToken = sessionManager.refreshToken
        if (refreshToken.isNullOrBlank()) {
            sessionManager.clear()
            splashMessage = "A munkamenet lejárt, jelentkezz be újra"
            return
        }

        // [Auto Login 4] Hívás: AuthRepository.refreshTokens -> POST /auth/local/refresh.
        AuthRepository().refreshTokens(refreshToken)
            .onSuccess { tokens ->
                if (tokens.accessToken.isNullOrBlank()) {
                    sessionManager.clear()
                    splashMessage = "A munkamenet lejárt, jelentkezz be újra"
                } else {
                    // [Auto Login 8] Siker: az új tokenek mentése (a felhasználó adatai maradnak). Innentől minden kérés az új
                    //     access tokennel megy.
                    sessionManager.updateTokens(tokens.accessToken, tokens.refreshToken ?: refreshToken)
                    val name = sessionManager.username
                    splashMessage = if (name.isNullOrBlank()) "Üdv újra!" else "Üdv újra, $name!"
                }
            }
            // [Auto Login 10] Hiba (lejárt vagy érvénytelen refresh token, nincs hálózat): a session törlődik, így a
            //     NavGraph a Login képernyőt választja.
            .onFailure {
                sessionManager.clear()
                splashMessage = "A munkamenet lejárt, jelentkezz be újra"
            }
    }

    // [Networking 5] Csak Android 17+ esetén kéri a helyi hálózat engedélyt; a konstans régebbi SDK-ban nincs,
    //     ezért a szöveges nevet használjuk.
    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 37 && // Android 17+
            checkSelfPermission(LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED
        ) {
            requestLocalNetworkPermission.launch(LOCAL_NETWORK_PERMISSION)
        }
    }
}
