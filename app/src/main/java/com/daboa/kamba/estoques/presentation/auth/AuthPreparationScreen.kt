package com.daboa.kamba.estoques.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.daboa.kamba.estoques.data.auth.AuthRepositoryImpl
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.domain.auth.AuthResult
import com.daboa.kamba.estoques.domain.auth.AuthSession
import com.daboa.kamba.estoques.domain.auth.BootstrapState
import kotlinx.coroutines.launch

@Composable
fun AuthPreparationScreen() {
    val appContext = LocalContext.current.applicationContext
    val repository = remember(appContext) {
        AuthRepositoryImpl(AppDatabase.getInstance(appContext))
    }
    val sessionUser by AuthSession.user.collectAsState()
    var bootstrapState by remember { mutableStateOf<BootstrapState?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(repository) {
        bootstrapState = repository.bootstrapState()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (sessionUser != null) {
            AuthenticatedHome(
                displayName = sessionUser!!.displayName,
                feedback = message,
                busy = busy,
                onLogout = {
                    scope.launch {
                        busy = true
                        val auditSaved = repository.logout()
                        busy = false
                        message = if (auditSaved) null else {
                            "A sessão foi encerrada, mas não foi possível guardar o evento de auditoria."
                        }
                    }
                },
                onChangePassword = { currentPassword, newPassword, confirmation ->
                    scope.launch {
                        busy = true
                        message = null
                        val result = repository.changePassword(currentPassword, newPassword, confirmation)
                        busy = false
                        message = when (result) {
                            is AuthResult.Success -> "Senha alterada com sucesso."
                            AuthResult.InvalidInput -> "Não foi possível alterar a senha. Confirma os requisitos e a confirmação da nova senha."
                            AuthResult.InvalidCredentials -> "A senha atual está incorreta."
                            AuthResult.Failure -> "Não foi possível alterar a senha porque ocorreu uma falha local. Tenta novamente."
                            AuthResult.AlreadyConfigured, is AuthResult.Locked -> "Não foi possível concluir a alteração da senha. Tenta novamente."
                        }
                    }
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "DABOA Kamba Estoques",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "APK 0.1 · Autenticação local",
                    style = MaterialTheme.typography.titleMedium
                )

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        text = "Acesso local, sem conta predefinida. A primeira configuração cria o administrador neste dispositivo.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                when (val state = bootstrapState) {
                    null -> CircularProgressIndicator()
                    BootstrapState.Unavailable -> {
                        Text(
                            "Não foi possível consultar a base de dados local. Nenhum acesso foi concedido.",
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    bootstrapState = null
                                    bootstrapState = repository.bootstrapState()
                                }
                            },
                            enabled = !busy
                        ) { Text("Tentar novamente") }
                    }
                    BootstrapState.NeedsInitialAdmin -> InitialAdminSetupForm(
                        busy = busy,
                        onSubmit = { name, login, password, confirmation ->
                            scope.launch {
                                busy = true
                                message = null
                                val result = repository.createInitialAdmin(name, login, password, confirmation)
                                busy = false
                                when (result) {
                                    is AuthResult.Success -> {
                                        bootstrapState = BootstrapState.LoginRequired
                                        message = "Administrador criado. Entra agora com as tuas credenciais."
                                    }
                                    AuthResult.InvalidInput -> message =
                                        "Confirma os campos: nome, utilizador válido e senha com 10 a 128 caracteres."
                                    AuthResult.AlreadyConfigured -> {
                                        bootstrapState = repository.bootstrapState()
                                        message = "A configuração inicial já foi concluída. Entra com a conta existente."
                                    }
                                    else -> message =
                                        "Não foi possível guardar a configuração. Verifica o armazenamento local e tenta novamente."
                                }
                            }
                        }
                    )
                    BootstrapState.LoginRequired -> LoginForm(
                        busy = busy,
                        onSubmit = { login, password ->
                            scope.launch {
                                busy = true
                                message = null
                                when (repository.login(login, password)) {
                                    is AuthResult.Success -> message = null
                                    AuthResult.InvalidCredentials -> message =
                                        "Não foi possível entrar. Verifica os dados ou tenta novamente mais tarde."
                                    is AuthResult.Locked -> message =
                                        "Não foi possível entrar. Verifica os dados ou tenta novamente mais tarde."
                                    AuthResult.InvalidInput -> message =
                                        "Não foi possível entrar. Verifica os dados ou tenta novamente mais tarde."
                                    AuthResult.AlreadyConfigured -> message =
                                        "Não foi possível concluir a operação. Tenta novamente."
                                    AuthResult.Failure -> message =
                                        "O acesso não foi concedido porque ocorreu uma falha local. Tenta novamente."
                                }
                                busy = false
                            }
                        }
                    )
                }

                if (message != null) {
                    Text(
                        text = message!!,
                        color = if (message!!.startsWith("Não foi possível") ||
                            message!!.startsWith("A sessão foi encerrada")) {
                            MaterialTheme.colorScheme.error
                        } else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (busy) CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun InitialAdminSetupForm(
    busy: Boolean,
    onSubmit: (String, String, String, String) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    // Passwords intentionally use ephemeral state, never rememberSaveable.
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val cleanLogin = login.trim()
    val validLogin = cleanLogin.length in 3..32 &&
        cleanLogin.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
    val valid = displayName.trim().length in 2..80 &&
        validLogin && password.length in 10..128 && password == confirmation

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configuração inicial do administrador", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nome do administrador") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy
        )
        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Nome de utilizador (3–32 caracteres)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Criar senha (10–128 caracteres)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        OutlinedTextField(
            value = confirmation,
            onValueChange = { confirmation = it },
            label = { Text("Confirmar senha") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Button(
            onClick = {
                val submittedPassword = password
                val submittedConfirmation = confirmation
                password = ""
                confirmation = ""
                onSubmit(displayName, login, submittedPassword, submittedConfirmation)
            },
            enabled = valid && !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Criar administrador") }
    }
}

@Composable
private fun LoginForm(
    busy: Boolean,
    onSubmit: (String, String) -> Unit
) {
    var login by remember { mutableStateOf("") }
    // Password state is ephemeral and is cleared before the operation starts.
    var password by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Entrar no aplicativo", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Nome de utilizador") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Senha") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Button(
            onClick = {
                val submittedPassword = password
                password = ""
                onSubmit(login, submittedPassword)
            },
            enabled = login.isNotBlank() && login.length <= 128 &&
                password.isNotEmpty() && password.length <= 128 && !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Entrar") }
    }
}

@Composable
private fun AuthenticatedHome(
    displayName: String,
    feedback: String?,
    busy: Boolean,
    onLogout: () -> Unit,
    onChangePassword: (String, String, String) -> Unit
) {
    var showingPasswordChange by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "DABOA Kamba Estoques",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text("Sessão autenticada", style = MaterialTheme.typography.titleLarge)
        Text("Bem-vindo, $displayName.")
        Text(
            "Esta é a área protegida mínima da APK 0.1. Os módulos de stock ainda não fazem parte desta etapa.",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(
            onClick = { showingPasswordChange = !showingPasswordChange },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (showingPasswordChange) "Cancelar alteração de senha" else "Alterar senha")
        }

        if (showingPasswordChange) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text("Senha atual") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Nova senha (10–128 caracteres)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Confirmar nova senha") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Button(
                    onClick = {
                        val submittedCurrent = currentPassword
                        val submittedNew = newPassword
                        val submittedConfirmation = confirmation
                        onChangePassword(submittedCurrent, submittedNew, submittedConfirmation)
                        currentPassword = ""
                        newPassword = ""
                        confirmation = ""
                    },
                    enabled = !busy && currentPassword.isNotEmpty() &&
                        newPassword.length in 10..128 &&
                        newPassword == confirmation,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar nova senha") }
            }
        }

        if (feedback != null) {
            Text(
                text = feedback,
                color = if (feedback.startsWith("Não foi possível") ||
                    feedback.startsWith("A senha atual está incorreta")) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Button(onClick = onLogout, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Terminar sessão")
        }
    }
}
