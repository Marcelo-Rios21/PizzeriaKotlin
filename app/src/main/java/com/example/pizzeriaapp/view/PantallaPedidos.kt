package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.viewmodel.EstadoSeleccionPedido

@Composable
fun PantallaPedidos(
    clientes: List<Cliente>,
    productos: List<Producto>,
    seleccion: EstadoSeleccionPedido,
    mensaje: String?,
    habilitado: Boolean,
    onSeleccionarCliente: (Int) -> Unit,
    onAgregarProducto: (Int) -> Unit,
    onQuitarProducto: (Int) -> Unit,
    onNotasChange: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    ContenidoPantalla {
        Text(
            text = "Registrar pedido",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = "Selecciona un cliente",
            style = MaterialTheme.typography.titleMedium
        )

        if (clientes.isEmpty()) {
            Text("No hay clientes registrados.")
        }

        clientes.forEach { cliente ->
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = seleccion.clienteId == cliente.id,
                    onClick = {
                        onSeleccionarCliente(cliente.id)
                    },
                    enabled = habilitado,
                    modifier = Modifier.testTag(
                        "cliente-${cliente.id}"
                    )
                )

                Text("#${cliente.id} - ${cliente.nombre}")
            }
        }

        Text(
            text = "Selecciona productos y cantidades",
            style = MaterialTheme.typography.titleMedium
        )

        if (productos.isEmpty()) {
            Text("No hay productos registrados.")
        }

        productos.forEach { producto ->

            val cantidad = seleccion.productoIds.count {
                it == producto.id
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text("#${producto.id} - ${producto.nombre}")
                    Text(
                        text = "${producto.precio} CLP",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                TextButton(
                    enabled = habilitado && cantidad > 0,
                    onClick = {
                        onQuitarProducto(producto.id)
                    },
                    modifier = Modifier.testTag(
                        "quitar-producto-${producto.id}"
                    )
                ) {
                    Text("-")
                }

                Text(cantidad.toString())

                TextButton(
                    enabled = habilitado,
                    onClick = {
                        onAgregarProducto(producto.id)
                    },
                    modifier = Modifier.testTag(
                        "agregar-producto-${producto.id}"
                    )
                ) {
                    Text("+")
                }
            }
        }

        OutlinedTextField(
            value = seleccion.notas,
            onValueChange = onNotasChange,
            label = { Text("Observaciones (opcional)") },
            enabled = habilitado,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = habilitado,
            onClick = onRegistrar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar pedido")
        }

        MensajePantalla(mensaje)
    }
}
