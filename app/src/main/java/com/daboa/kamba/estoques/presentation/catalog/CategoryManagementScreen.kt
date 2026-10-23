package com.daboa.kamba.estoques.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.daboa.kamba.estoques.data.local.CategoryEntity
import com.daboa.kamba.estoques.data.local.CategoryRepository
import com.daboa.kamba.estoques.data.local.CategoryResult
import kotlinx.coroutines.launch

@Composable
fun CategoryManagementScreen(
    repository: CategoryRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var categories by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showDeactivate by remember { mutableStateOf<CategoryEntity?>(null) }

    fun refresh(query: String = search) {
        scope.launch {
            categories = repository.search(query)
        }
    }

    LaunchedEffect(repository) { refresh("") }

    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Categorias", style = MaterialTheme.typography.headlineMedium)
        Text("Organize os produtos sem alterar as quantidades em stock.",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = search,
            onValueChange = { search = it; refresh(it) },
            label = { Text("Pesquisar categoria") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; message = null },
                label = { Text(if (editing == null) "Nova categoria" else "Editar categoria") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(onClick = {
                scope.launch {
                    val result = editing?.let { repository.rename(it.id, name) }
                        ?: repository.create(name)
                    when (result) {
                        is CategoryResult.Success -> {
                            name = ""
                            editing = null
                            message = "Categoria guardada."
                            refresh()
                        }
                        is CategoryResult.Invalid -> message = result.message
                        CategoryResult.DuplicateName -> message = "Já existe uma categoria com esse nome."
                        CategoryResult.NotFound -> message = "A categoria já não existe. Atualize a lista."
                    }
                }
            }) { Text(if (editing == null) "Adicionar" else "Guardar") }
        }
        if (editing != null) {
            TextButton(onClick = { editing = null; name = ""; message = null }) {
                Text("Cancelar edição")
            }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(2.dp))
        if (categories.isEmpty()) {
            Text("Nenhuma categoria encontrada.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.id }) { category ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(category.name, style = MaterialTheme.typography.titleMedium)
                                Text("Ativa", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = {
                                editing = category
                                name = category.name
                                message = null
                            }) { Text("Editar") }
                            TextButton(onClick = { showDeactivate = category }) { Text("Desativar") }
                        }
                    }
                }
            }
        }
    }

    showDeactivate?.let { category ->
        AlertDialog(
            onDismissRequest = { showDeactivate = null },
            title = { Text("Desativar categoria?") },
            text = { Text("“${category.name}” deixará de aparecer nas categorias ativas. O registo será preservado.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        when (repository.deactivate(category.id)) {
                            is CategoryResult.Success -> {
                                message = "Categoria desativada; o registo foi preservado."
                                refresh()
                            }
                            CategoryResult.NotFound -> message = "A categoria já não existe."
                            else -> message = "Não foi possível desativar a categoria."
                        }
                        showDeactivate = null
                    }
                }) { Text("Desativar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeactivate = null }) { Text("Cancelar") }
            }
        )
    }
}
