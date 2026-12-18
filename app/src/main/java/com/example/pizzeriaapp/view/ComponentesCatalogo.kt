package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun FiltroCatalogo(): Pair<String, Boolean> {
    var consulta by rememberSaveable { mutableStateOf("") }
    var descendente by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(
        value = consulta,
        onValueChange = { consulta = it },
        label = { Text("Buscar") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    TextButton(onClick = { descendente = !descendente }) {
        Text(if (descendente) "Orden: Z-A" else "Orden: A-Z")
    }

    return consulta.trim() to descendente
}

@Composable
internal fun FiltroCategoria(categorias: List<String>): String {
    var seleccion by rememberSaveable { mutableStateOf("") }
    var abierto by remember { mutableStateOf(false) }

    val actual = seleccion.takeIf { it in categorias } ?: ""

    Box {
        OutlinedButton(onClick = { abierto = true }) {
            Text("Categoria: ${actual.ifBlank { "Todas" }}")
        }

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false }
        ) {
            DropdownMenuItem(
                text = { Text("Todas") },
                onClick = {
                    seleccion = ""
                    abierto = false
                }
            )

            categorias.forEach { categoria ->
                DropdownMenuItem(
                    text = { Text(categoria) },
                    onClick = {
                        seleccion = categoria
                        abierto = false
                    }
                )
            }
        }
    }

    return actual
}

@Composable
internal fun AccionesCatalogo(
    editar: () -> Unit,
    eliminar: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = editar) {
            Text("Editar")
        }

        TextButton(onClick = eliminar) {
            Text(
                "Eliminar",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
internal fun ConfirmarEliminacion(
    nombre: String,
    cancelar: () -> Unit,
    confirmar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = cancelar,
        title = { Text("Confirmar eliminacion") },
        text = {
            Text("Eliminar el registro de $nombre? Los pedidos existentes conservaran su historial.")
        },
        confirmButton = {
            TextButton(onClick = confirmar) {
                Text("Confirmar eliminacion")
            }
        },
        dismissButton = {
            TextButton(onClick = cancelar) {
                Text("Cancelar")
            }
        }
    )
}
