package com.daboa.kamba.estoques.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daboa.kamba.estoques.data.local.SectorEntity
import com.daboa.kamba.estoques.data.local.SectorRepository
import com.daboa.kamba.estoques.data.local.SectorResult
import kotlinx.coroutines.launch

@Composable
fun SectorManagementScreen(repository: SectorRepository, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var sectors by remember { mutableStateOf<List<SectorEntity>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<SectorEntity?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showDeactivate by remember { mutableStateOf<SectorEntity?>(null) }

    fun refresh(query: String = search) {
        scope.launch { sectors = repository.search(query) }
    }

    LaunchedEffect(repository) { refresh("") }

    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Setores", style = MaterialTheme.typography.headlineMedium)
        Text("Crie locais personalizados para organizar a operação.",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = search,
            onValueChange = { search = it; refresh(it) },
            label = { Text("Pesquisar setor") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; message = null },
                label = { Text(if (editing == null) "Novo setor" else "Renomear setor") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(onClick = {
                scope.launch {
                    val result = editing?.let { repository.rename(it.id, name) } ?: repository.create(name)
                    when (result) {
                        is SectorResult.Success -> {
                            name = ""; editing = null; message = "Setor guardado."; refresh()
                        }
                        is SectorResult.Invalid -> message = result.message
                        SectorResult.DuplicateName -> message = "Já existe um setor com esse nome."
                        SectorResult.NotFound -> message = "O setor já não existe. Atualize a lista."
                    }
                }
            }) { Text(if (editing == null) "Adicionar" else "Guardar") }
        }
        if (editing != null) TextButton(onClick = {
            editing = null; name = ""; message = null
        }) { Text("Cancelar edição") }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (sectors.isEmpty()) Text("Nenhum setor encontrado.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sectors, key = { it.id }) { sector ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sector.name, style = MaterialTheme.typography.titleMedium)
                            Text("Ativo", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            editing = sector; name = sector.name; message = null
                        }) { Text("Renomear") }
                        TextButton(onClick = { showDeactivate = sector }) { Text("Desativar") }
                    }
                }
            }
        }
    }

    showDeactivate?.let { sector ->
        AlertDialog(
            onDismissRequest = { showDeactivate = null },
            title = { Text("Desativar setor?") },
            text = { Text("“${sector.name}” deixará de aparecer nos setores ativos. O registo será preservado.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        when (repository.deactivate(sector.id)) {
                            is SectorResult.Success -> { message = "Setor desativado; o registo foi preservado."; refresh() }
                            SectorResult.NotFound -> message = "O setor já não existe."
                            else -> message = "Não foi possível desativar o setor."
                        }
                        showDeactivate = null
                    }
                }) { Text("Desativar") }
            },
            dismissButton = { OutlinedButton(onClick = { showDeactivate = null }) { Text("Cancelar") } }
        )
    }
}
