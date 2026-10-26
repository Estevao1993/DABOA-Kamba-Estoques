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
import com.daboa.kamba.estoques.data.local.CategoryRepository
import com.daboa.kamba.estoques.data.local.SectorRepository
import com.daboa.kamba.estoques.data.local.ProductRepository
import com.daboa.kamba.estoques.presentation.catalog.CategoryManagementScreen
import com.daboa.kamba.estoques.presentation.catalog.SectorManagementScreen
import com.daboa.kamba.estoques.presentation.catalog.ProductManagementScreen
import com.daboa.kamba.estoques.domain.auth.AuthResult
import com.daboa.kamba.estoques.domain.auth.AuthSession
import com.daboa.kamba.estoques.domain.auth.BootstrapState
import kotlinx.coroutines.launch

@Composable
fun AuthPreparationScreen() {
    val appContext = LocalContext.current.applicationContext
    val database = remember(appContext) { AppDatabase.getInstance(appContext) }
    val repository = remember(database) { AuthRepositoryImpl(database) }
    val categoryRepository = remember(database) { CategoryRepository(database) }
    val sectorRepository = remember(database) { SectorRepository(database) }
    val productRepository = remember(database) { ProductRepository(database) }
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
                categoryRepository = categoryRepository,
                sectorRepository = sectorRepository,
                productRepository = productRepository,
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
                onChangePin = { currentPin, newPin, confirmation ->
                    scope.launch {
                        busy = true
                        message = null
                        val result = repository.changePassword(currentPin, newPin, confirmation)
                        busy = false
                        message = when (result) {
                            is AuthResult.Success -> "PIN alterado com sucesso."
                            AuthResult.InvalidInput -> "Não foi possível alterar o PIN. Confirma que tem exatamente 6 algarismos e que a confirmação coincide."
                            AuthResult.InvalidCredentials -> "O PIN atual está incorreto."
                            AuthResult.Failure -> "Não foi possível alterar o PIN porque ocorreu uma falha local. Tenta novamente."
                            AuthResult.AlreadyConfigured, is AuthResult.Locked -> "Não foi possível concluir a alteração do PIN. Tenta novamente."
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
                        onSubmit = { name, login, pin, confirmation ->
                            scope.launch {
                                busy = true
                                message = null
                                val result = repository.createInitialAdmin(name, login, pin, confirmation)
                                busy = false
                                when (result) {
                                    is AuthResult.Success -> {
                                        bootstrapState = BootstrapState.LoginRequired
                                        message = "Administrador criado. Entra agora com as tuas credenciais."
                                    }
                                    AuthResult.InvalidInput -> message =
                                        "Confirma o nome, o utilizador e um PIN de 6 algarismos igual à confirmação."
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
                        onSubmit = { login, pin ->
                            scope.launch {
                                busy = true
                                message = null
                                when (repository.login(login, pin)) {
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
    // PIN values stay in ephemeral state; never use rememberSaveable.
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val cleanLogin = login.trim()
    val validLogin = cleanLogin.length in 3..32 &&
        cleanLogin.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
    val valid = displayName.trim().length in 2..80 &&
        validLogin && isValidPinInput(pin) && isValidPinInput(confirmation) && pin == confirmation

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
            value = pin,
            onValueChange = { pin = it.filter { ch -> ch in '0'..'9' }.take(6) },
            label = { Text("Criar PIN (6 algarismos)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        OutlinedTextField(
            value = confirmation,
            onValueChange = { confirmation = it.filter { ch -> ch in '0'..'9' }.take(6) },
            label = { Text("Confirmar PIN") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Button(
            onClick = {
                val submittedPin = pin
                val submittedConfirmation = confirmation
                pin = ""
                confirmation = ""
                onSubmit(displayName, login, submittedPin, submittedConfirmation)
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
    // PIN state is ephemeral and is cleared before the operation starts.
    var pin by remember { mutableStateOf("") }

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
            value = pin,
            onValueChange = { pin = it.filter { ch -> ch in '0'..'9' }.take(6) },
            label = { Text("PIN (6 algarismos)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Button(
            onClick = {
                val submittedPin = pin
                pin = ""
                onSubmit(login, submittedPin)
            },
            enabled = login.isNotBlank() && login.length <= 128 &&
                isValidPinInput(pin) && !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Entrar") }
    }
}

@Composable
private fun AuthenticatedHome(
    displayName: String,
    categoryRepository: CategoryRepository,
    sectorRepository: SectorRepository,
    productRepository: ProductRepository,
    feedback: String?,
    busy: Boolean,
    onLogout: () -> Unit,
    onChangePin: (String, String, String) -> Unit
) {
    var showingPinChange by remember { mutableStateOf(false) }
    var showingCategories by remember { mutableStateOf(false) }
    var showingSectors by remember { mutableStateOf(false) }
    var showingProducts by remember { mutableStateOf(false) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }

    if (showingProducts) {
        Column(modifier = Modifier.fillMaxSize()) {
            Button(
                onClick = { showingProducts = false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            ) { Text("Voltar à área principal") }
            ProductManagementScreen(
                repository = productRepository,
                categoryRepository = categoryRepository,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    if (showingSectors) {
        Column(modifier = Modifier.fillMaxSize()) {
            Button(
                onClick = { showingSectors = false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            ) { Text("Voltar à área principal") }
            SectorManagementScreen(
                repository = sectorRepository,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    if (showingCategories) {
        Column(modifier = Modifier.fillMaxSize()) {
            Button(
                onClick = { showingCategories = false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            ) { Text("Voltar à área principal") }
            CategoryManagementScreen(
                repository = categoryRepository,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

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
            "Área protegida local. Categorias, setores e produtos estão disponíveis para cadastro mestre.",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(
            onClick = { showingCategories = true },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Gerir categorias") }

        Button(
            onClick = { showingProducts = true },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Gerir produtos") }

        Button(
            onClick = { showingSectors = true },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Gerir setores") }

        Button(
            onClick = { showingPinChange = !showingPinChange },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (showingPinChange) "Cancelar alteração de PIN" else "Alterar PIN")
        }

        if (showingPinChange) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter { ch -> ch in '0'..'9' }.take(6) },
                    label = { Text("PIN atual") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { ch -> ch in '0'..'9' }.take(6) },
                    label = { Text("Novo PIN (6 algarismos)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it.filter { ch -> ch in '0'..'9' }.take(6) },
                    label = { Text("Confirmar novo PIN") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Button(
                    onClick = {
                        val submittedCurrentPin = currentPin
                        val submittedNewPin = newPin
                        val submittedConfirmation = confirmation
                        onChangePin(submittedCurrentPin, submittedNewPin, submittedConfirmation)
                        currentPin = ""
                        newPin = ""
                        confirmation = ""
                    },
                    enabled = !busy && isValidPinInput(currentPin) && isValidPinInput(newPin) &&
                        isValidPinInput(confirmation) && newPin == confirmation &&
                        currentPin != newPin,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar novo PIN") }
            }
        }

        if (feedback != null) {
            Text(
                text = feedback,
                color = if (feedback.startsWith("Não foi possível") ||
                    feedback.startsWith("O PIN atual está incorreto")) {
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


private fun isValidPinInput(value: String): Boolean =
    value.length == 6 && value.all { it in '0'..'9' }
