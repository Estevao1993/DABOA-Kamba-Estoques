package com.daboa.kamba.estoques.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

private enum class AuthPreviewMode {
    INITIAL_ADMIN_SETUP,
    LOGIN
}

/**
 * UI scaffold only. It deliberately does not create users or authenticate until
 * the persistence, password derivation, lockout and session use cases are wired.
 */
@Composable
fun AuthPreparationScreen() {
    var mode by rememberSaveable { mutableStateOf(AuthPreviewMode.INITIAL_ADMIN_SETUP) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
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
                text = "APK 0.1 · Fundação e autenticação local",
                style = MaterialTheme.typography.titleMedium
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(
                    text = "Prévia técnica: os ecrãs estão preparados, mas a autenticação ainda não está ligada à base de dados. Não introduzas uma senha real nesta versão de estrutura.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { mode = AuthPreviewMode.INITIAL_ADMIN_SETUP }) {
                    Text("Configurar administrador")
                }
                TextButton(onClick = { mode = AuthPreviewMode.LOGIN }) {
                    Text("Login")
                }
            }

            when (mode) {
                AuthPreviewMode.INITIAL_ADMIN_SETUP -> InitialAdminSetupForm()
                AuthPreviewMode.LOGIN -> LoginForm()
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Estado: estrutura visual em preparação; nenhuma conta é criada e nenhum acesso é concedido.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun InitialAdminSetupForm() {
    var displayName by rememberSaveable { mutableStateOf("") }
    var login by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configuração inicial do administrador", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nome do administrador") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Nome de utilizador") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Criar senha") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirmar senha") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text("Criar administrador — ainda não ativo")
        }
    }
}

@Composable
private fun LoginForm() {
    var login by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Entrar no aplicativo", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Nome de utilizador") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Senha") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text("Entrar — ainda não ativo")
        }
    }
}
