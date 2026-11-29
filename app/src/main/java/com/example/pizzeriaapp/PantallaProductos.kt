package com.example.pizzeriaapp

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun PantallaProductos(
    viewModel: ResumenViewModel,
    habilitado: Boolean
) {
    var nombreProducto by rememberSaveable { mutableStateOf("") }
    var precioProducto by rememberSaveable { mutableStateOf("") }

    ContenidoPantalla {
        Text(
            text = "Registrar producto",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = nombreProducto,
            onValueChange = { nombreProducto = it },
            label = { Text("Nombre del producto") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = precioProducto,
            onValueChange = { precioProducto = it },
            label = { Text("Precio en CLP") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = habilitado,
            onClick = {
                if (viewModel.registrarProducto(
                    nombreProducto,
                    precioProducto
                )) {
                    nombreProducto = ""
                    precioProducto = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar producto")
        }
    }
}
