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

// [Register 3] A képernyő állapota: mezők, töltés, hiba, sikeres regisztráció.
data class RegisterUiState(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRegistered: Boolean = false
) {
    // A két jelszó eltér (csak akkor jelezzük, ha a megerősítő mező már nem üres)
    // [Register 4] A két jelszó eltér-e (csak ha a megerősítő mező már nem üres). Ez adja a piros keretet és a
    //     hibaszöveget.
    val passwordMismatch: Boolean
        get() = confirmPassword.isNotEmpty() && password != confirmPassword
}

// [Register 5] A ViewModel: mezők kezelése, validálás, a regisztrációs hívás.
class RegisterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    // [Register 7] Felhasználónév változás.
    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    // [Register 8] Email változás.
    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    // [Register 9] Jelszó változás.
    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    // [Register 10] Jelszó-megerősítés változás; közben a passwordMismatch azonnal újraszámolódik.
    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, error = null) }
    }

    // [Register 14] A regisztráció menete: validálás, töltés indítása, hálózati hívás, siker vagy hiba.
    fun register() {
        val state = _uiState.value
        val username = state.username.trim()
        val email = state.email.trim()

        // [Register 15] Kliens oldali validálás a küldés előtt; hibánál toast, nincs kérés.
        validate(username, email, state.password, state.confirmPassword)?.let { message ->
            _uiState.update { it.copy(error = message) }
            return
        }

        if (state.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            // [Register 17] Hívás: AuthRepository.register -> AuthApi.signUp -> POST /auth/local/signup.
            repository.register(
                username = username,
                email = email,
                password = state.password
            )
                // [Register 20] Siker: a signup is session-t ad vissza, ezért a regisztráció után rögtön be vagyunk lépve.
                .onSuccess { response ->
                    persistSession(response)
                    _uiState.update { it.copy(isLoading = false, isRegistered = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Sikertelen regisztráció. Próbáld újra."
                        )
                    }
                }
        }
    }

    // [Register 21] Tokenek és felhasználó mentése a SessionManager-be (ugyanaz, mint belépésnél).
    private fun persistSession(response: LoginResponse) {
        sessionManager.saveSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = response.user?.id,
            email = response.user?.email,
            username = response.user?.profile?.username
        )
    }

    // [Register 16] Szabályok: nem üres név és email, érvényes email, jelszó legalább 6 karakter, a két jelszó
    //     egyezik.
    private fun validate(
        username: String,
        email: String,
        password: String,
        confirmPassword: String
    ): String? = when {
        username.isEmpty() -> "A felhasználónév megadása kötelező"
        email.isEmpty() -> "Az email megadása kötelező"
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Adj meg érvényes email címet"
        password.length < 6 -> "A jelszónak legalább 6 karakterből kell állnia"
        password != confirmPassword -> "A jelszavak nem egyeznek"
        else -> null
    }
}

// [Register 2] A Register képernyő: felhasználónév, email, jelszó és jelszó-megerősítés. Állapotot olvas,
//     eseményt jelez.
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel = viewModel()
) {
    // [Register 6] Az állapot életciklus-tudatos gyűjtése.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // [Register 22] Siker után toast, majd az onRegisterSuccess hívás: a NavGraph a Home felé navigál.
    LaunchedEffect(uiState.isRegistered) {
        if (uiState.isRegistered) {
            Toast.makeText(context, "Sikeres regisztráció!", Toast.LENGTH_SHORT).show()
            onRegisterSuccess()
        }
    }

    // [Register 24] Hibaüzenet toast-ban (pl. a szerver visszautasítja a már létező emailt).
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
            text = "Regisztráció",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        OutlinedTextField(
            value = uiState.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text("Felhasználónév") },
            enabled = !uiState.isLoading,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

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

        // Jelszó eltérés esetén mindkét mező piros keretet kap, a magyarázat a megerősítő mező alatt jelenik meg
        // [Register 11] Jelszó mező: eltérés esetén piros keret (isError).
        OutlinedTextField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text("Jelszó") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = uiState.passwordMismatch,
            enabled = !uiState.isLoading,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // [Register 12] Megerősítő mező: eltérés esetén piros keret és a hibaszöveg a mező alatt (supportingText).
        OutlinedTextField(
            value = uiState.confirmPassword,
            onValueChange = viewModel::onConfirmPasswordChange,
            label = { Text("Jelszó megerősítése") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = uiState.passwordMismatch,
            supportingText = {
                if (uiState.passwordMismatch) {
                    Text("A két jelszó nem egyezik meg!")
                }
            },
            enabled = !uiState.isLoading,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // [Register 13] Regisztráció gomb: viewModel.register(); töltés alatt tiltva.
        Button(
            onClick = viewModel::register,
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
                Text(text = "Fiók létrehozása")
            }
        }
    }
}
