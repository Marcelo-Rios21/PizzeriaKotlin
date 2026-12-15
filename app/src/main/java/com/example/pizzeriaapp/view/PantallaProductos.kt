package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.pizzeriaapp.viewmodel.EstadoProducto
import com.example.pizzeriaapp.model.Producto
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

@Composable
fun PantallaProductos(
    estado: EstadoProducto,
    productos: List<Producto>,
    habilitado: Boolean,
    onNombreChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    ContenidoPantalla {
        Text(
            text = "Registrar producto",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = estado.nombre,
            onValueChange = onNombreChange,
            label = { Text("Nombre del producto") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.precio,
            onValueChange = onPrecioChange,
            label = { Text("Precio en CLP") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = habilitado,
            onClick = onRegistrar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar producto")
        }

        MensajePantalla(estado.mensaje)

        Text(
            "Catalogo de productos",
            style = MaterialTheme.typography.titleLarge
        )

        if (productos.isEmpty()) {
            Text("No hay productos registrados.")
        }

        productos.forEach { producto ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("#${producto.id} - ${producto.nombre}")
                    Text("${producto.precio} CLP")
                }
            }
        }
    }
}
