package com.example.lab1

import android.app.Application
import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lab1.network.AuthRepository
import com.example.lab1.network.models.LoginResponse
import com.example.lab1.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// [Login 3] A képernyő teljes állapota egy immutable objektumban: mezők, töltés, hiba, sikeres belépés.
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false
)

// [Login 4] A ViewModel túléli a konfigurációváltást; ő hívja a repository-t és tárolja az UI állapotot.
class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val sessionManager = SessionManager.getInstance(application)

    // [Login 5] Privát módosítható StateFlow + publikus csak olvasható uiState: az UI nem írhatja közvetlenül az
    //     állapotot.
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // [Login 8] Új email érték az állapotba, a korábbi hibaüzenet törlődik.
    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    // [Login 10] Új jelszó érték az állapotba, a korábbi hibaüzenet törlődik.
    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    // [Login 12] A belépés menete: validálás, töltés indítása, hálózati hívás korutinban, siker vagy hiba
    //     kezelése.
    fun login() {
        val state = _uiState.value
        val email = state.email.trim()

        // [Login 13] Kliens oldali validálás a hálózati hívás előtt; hibánál toast jelenik meg és nem megy kérés.
        validate(email, state.password)?.let { message ->
            _uiState.update { it.copy(error = message) }
            return
        }

        // [Login 15] Védelem a dupla kattintás ellen: töltés közben nem indul új kérés.
        if (state.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null) }

        // [Login 16] Korutin a ViewModel életciklusához kötve: a hálózati hívás nem blokkolja az UI-t, és a ViewModel
        //     megszűnésekor leáll.
        viewModelScope.launch {
            // [Login 17] Hívás: AuthRepository.login -> AuthApi.signIn -> POST /auth/local/signin.
            repository.login(email, state.password)
                // [Login 23] Siker: a session mentése, majd isLoggedIn = true. Az UI ebből tudja, hogy tovább kell lépni.
                .onSuccess { response ->
                    // [Login 24] Tokenek és felhasználói adatok mentése a SessionManager-be: ebből tud később az app auto-login-
                    //     olni.
                    persistSession(response)
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                }
                // [Login 29] Hiba: a töltés vége, és a szerver üzenete az állapotba kerül.
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Sikertelen belépés. Próbáld újra."
                        )
                    }
                }
        }
    }

    // [Login 25] A válaszból kiszedi a tokeneket, a user id-t, az emailt és a felhasználónevet, és átadja a
    //     SessionManager-nek.
    private fun persistSession(response: LoginResponse) {
        sessionManager.saveSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = response.user?.id,
            email = response.user?.email,
            username = response.user?.profile?.username
        )
    }

    // [Login 14] Szabályok: nem üres email, érvényes email formátum (Patterns.EMAIL_ADDRESS), jelszó legalább 6
    //     karakter. A visszatérés a hibaüzenet vagy null.
    private fun validate(email: String, password: String): String? = when {
        email.isEmpty() -> "Az email megadása kötelező"
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Adj meg érvényes email címet"
        password.length < 6 -> "A jelszónak legalább 6 karakterből kell állnia"
        else -> null
    }
}

// [Login 2] A Login képernyő: csak állapotot olvas a ViewModel-ből és eseményeket ad vissza (állapot lefelé,
//     események felfelé).
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToResetPassword: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = viewModel()
) {
    // [Login 6] A StateFlow gyűjtése életciklus-tudatosan: csak akkor frissít, ha a képernyő látható.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // [Login 27] Mellékhatás (toast + navigáció) LaunchedEffect-ben, nem a kompozícióban: egyszer fut, amikor az
    //     isLoggedIn igazra vált.
    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) {
            Toast.makeText(context, "Sikeres belépés!", Toast.LENGTH_SHORT).show()
            onLoginSuccess()
        }
    }

    // [Login 30] Hibaüzenet megjelenítése toast-tal, amikor az error mező megváltozik.
    LaunchedEffect(uiState.error) {
        uiState.error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Bejelentkezés",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // [Login 7] Email mező: gépeléskor az onEmailChange frissíti az állapotot; töltés közben le van tiltva.
        OutlinedTextField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            enabled = !uiState.isLoading,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // [Login 9] Jelszó mező (PasswordVisualTransformation: pontokkal takarja a bevitelt).
        OutlinedTextField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text("Jelszó") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            enabled = !uiState.isLoading,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Elfelejtett jelszó: a Reset Password képernyőre visz
        // [Login 31] Elfelejtett jelszó: a Reset Password képernyőre visz.
        TextButton(
            onClick = onNavigateToResetPassword,
            enabled = !uiState.isLoading,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Elfelejtett jelszó?")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // [Login 11] Belépés gomb: viewModel.login(); töltés alatt le van tiltva (dupla küldés ellen), a körforgó
        //     jelzi a folyamatot.
        Button(
            onClick = viewModel::login,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(text = "Belépés")
            }
        }

        // [Login 32] Regisztráció: a Register képernyőre visz.
        TextButton(
            onClick = onNavigateToRegister,
            enabled = !uiState.isLoading
        ) {
            Text("Nincs fiókod? Regisztráció")
        }
    }
}
