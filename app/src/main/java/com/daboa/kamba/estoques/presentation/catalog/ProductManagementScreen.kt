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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.daboa.kamba.estoques.data.local.ProductEntity
import com.daboa.kamba.estoques.data.local.ProductRepository
import com.daboa.kamba.estoques.data.local.ProductResult
import kotlinx.coroutines.launch

@Composable
fun ProductManagementScreen(
    repository: ProductRepository,
    categoryRepository: CategoryRepository,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf<List<ProductEntity>>(emptyList()) }
    var categories by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("un") }
    var quantityType by remember { mutableStateOf("CONTAVEL") }
    var categoryMenu by remember { mutableStateOf(false) }
    var unitMenu by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var deactivateTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    fun refresh(query: String = search) {
        scope.launch { products = repository.search(query) }
    }

    LaunchedEffect(repository, categoryRepository) {
        categories = categoryRepository.listActive()
        if (categoryId.isBlank()) categoryId = categories.firstOrNull()?.id.orEmpty()
        refresh("")
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Produtos", style = MaterialTheme.typography.headlineMedium)
                Text("Cadastro mestre; não altera quantidades em stock.")
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it; refresh(it) },
                    label = { Text("Pesquisar produto ou código") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; message = null },
                    label = { Text(if (editingProduct == null) "Nome do produto" else "Editar nome do produto") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it; message = null },
                    label = { Text("Código (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { categoryMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(categories.firstOrNull { it.id == categoryId }?.name ?: "Selecionar categoria")
                        }
                        DropdownMenu(
                            expanded = categoryMenu,
                            onDismissRequest = { categoryMenu = false }
                        ) {
                            categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.name) },
                                    onClick = { categoryId = category.id; categoryMenu = false }
                                )
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { typeMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (quantityType == "CONTAVEL") "Contável" else "Mensurável")
                        }
                        DropdownMenu(
                            expanded = typeMenu,
                            onDismissRequest = { typeMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Contável") },
                                onClick = { quantityType = "CONTAVEL"; unit = "un"; typeMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Mensurável") },
                                onClick = {
                                    quantityType = "MENSURAVEL"
                                    if (unit == "un") unit = "kg"
                                    typeMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { unitMenu = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Unidade-base: $unit")
                }
                DropdownMenu(
                    expanded = unitMenu,
                    onDismissRequest = { unitMenu = false }
                ) {
                    (if (quantityType == "CONTAVEL") listOf("un") else listOf("kg", "g", "L", "mL", "m"))
                        .forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { unit = option; unitMenu = false }
                            )
                        }
                }
                Button(
                    onClick = {
                        scope.launch {
                            val result = editingProduct?.let {
                                repository.update(it.id, name, code, categoryId, unit, quantityType)
                            } ?: repository.create(name, code, categoryId, unit, quantityType)
                            when (result) {
                                is ProductResult.Success -> {
                                    name = ""
                                    code = ""
                                    editingProduct = null
                                    message = "Produto guardado."
                                    refresh()
                                }
                                is ProductResult.Invalid -> message = result.message
                                ProductResult.DuplicateCode -> message = "Já existe um produto com esse código."
                                ProductResult.CategoryUnavailable -> {
                                    categories = categoryRepository.listActive()
                                    message = "Seleciona uma categoria ativa."
                                }
                                ProductResult.NotFound -> message = "O produto já não existe."
                            }
                        }
                    },
                    enabled = name.isNotBlank() && categoryId.isNotBlank() && categories.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (editingProduct == null) "Adicionar produto" else "Guardar alterações")
                }
                if (editingProduct != null) {
                    TextButton(onClick = {
                        editingProduct = null
                        name = ""
                        code = ""
                        message = null
                    }) {
                        Text("Cancelar edição")
                    }
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                Text("Lista de produtos", style = MaterialTheme.typography.titleLarge)
                if (products.isEmpty()) Text("Nenhum produto encontrado.")
            }
        }

        items(products, key = { it.id }) { product ->
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(product.name, style = MaterialTheme.typography.titleMedium)
                    Text("Código: " + (product.code ?: "—") + " · " + product.baseUnit)
                    Text(categories.firstOrNull { it.id == product.categoryId }?.name ?: "Categoria indisponível")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            editingProduct = product
                            name = product.name
                            code = product.code.orEmpty()
                            categoryId = product.categoryId
                            unit = product.baseUnit
                            quantityType = product.quantityType
                            message = null
                        }) { Text("Editar") }
                        TextButton(onClick = { deactivateTarget = product }) { Text("Desativar") }
                    }
                }
            }
        }
    }

    deactivateTarget?.let { product ->
        AlertDialog(
            onDismissRequest = { deactivateTarget = null },
            title = { Text("Desativar produto?") },
            text = {
                Text("O produto selecionado deixará de aparecer nos produtos ativos. O registo será preservado.")
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        message = when (repository.deactivate(product.id)) {
                            is ProductResult.Success -> "Produto desativado; o registo foi preservado."
                            else -> "Não foi possível desativar o produto."
                        }
                        refresh()
                        deactivateTarget = null
                    }
                }) { Text("Desativar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { deactivateTarget = null }) { Text("Cancelar") }
            }
        )
    }
}
