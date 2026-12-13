package com.fays.slixer.feature.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fays.slixer.domain.auth.AuthRepository
import com.fays.slixer.domain.auth.AuthState
import kotlinx.coroutines.flow.first
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@HiltViewModel
class AuthViewModel @Inject constructor(private val repository: AuthRepository) : ViewModel() {
    val state = repository.state
    init { viewModelScope.launch { repository.restoreSession() } }
    fun authenticate(mode: String, email: String, password: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(when (mode) {
                "register" -> repository.register(email, password)
                "forgot" -> repository.requestPasswordReset(email)
                else -> repository.signIn(email, password)
            })
        }
    }
    fun googleSignIn(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch { onResult((repository as? com.fays.slixer.data.auth.SupabaseAuthRepository)?.googleSignInUrl() ?: Result.failure(IllegalStateException("Google sign-in is unavailable."))) }
    }
}

@Composable
fun AuthScreen(onContinue: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val authState by viewModel.state.collectAsState(initial = AuthState.Unauthenticated)
    androidx.compose.runtime.LaunchedEffect(authState) { if (authState is AuthState.Authenticated) onContinue() }
    var mode by rememberSaveable { mutableStateOf(AuthMode.SignIn) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }
    // A pending request cannot survive process recreation; never restore this as true.
    var busy by androidx.compose.runtime.remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val emailValid = email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
    val passwordValid = password.length >= 8
    val canContinue = emailValid && (mode == AuthMode.Forgot || passwordValid) &&
        (mode != AuthMode.Register || confirm == password)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("slixer", fontSize = 40.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(mode.title, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text("Your people, your spaces.", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = email.isNotEmpty() && !emailValid, modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        if (mode != AuthMode.Forgot) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it }, label = { Text("Password") },
                visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Hide" else "Show") } },
                isError = password.isNotEmpty() && !passwordValid, modifier = Modifier.fillMaxWidth(), singleLine = true,
            )
            if (mode == AuthMode.Register) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm password") },
                    visualTransformation = PasswordVisualTransformation(), isError = confirm.isNotEmpty() && confirm != password,
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        }
        if (mode == AuthMode.SignIn) TextButton(onClick = { mode = AuthMode.Forgot }) { Text("Forgot password?") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            scope.launch {
                busy = true
                viewModel.authenticate(mode.name.lowercase(), email.trim(), password) { result ->
                    busy = false
                    result.onSuccess {
                    if (mode == AuthMode.Forgot) message = "If the account exists, a reset email is on its way."
                    else if (mode == AuthMode.Register) {
                        message = "Check your email to confirm your account, then sign in."
                        mode = AuthMode.SignIn
                    } else onContinue()
                }.onFailure { message = it.message ?: "Request failed. Please try again." }
                }
            }
        }, enabled = canContinue && !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Please wait…" else mode.action)
        }
        if (mode == AuthMode.SignIn) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                busy = true
                viewModel.googleSignIn { result ->
                    busy = false
                    result.onSuccess { url -> runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }.onFailure { message = it.message ?: "Could not open Google sign-in." } }
                        .onFailure { message = it.message ?: "Google sign-in could not start." }
                }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Continue with Google") }
        }
        TextButton(onClick = { mode = if (mode == AuthMode.Register) AuthMode.SignIn else AuthMode.Register }) {
            Text(if (mode == AuthMode.Register) "Already have an account? Sign in" else "Create an account")
        }
        if (message.isNotBlank()) Text(message, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Authentication is provided by Supabase. Email confirmation may be required.",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private enum class AuthMode(val title: String, val action: String) {
    SignIn("Welcome back", "Sign in"), Register("Create your account", "Create account"), Forgot("Reset your password", "Send reset link")
}
