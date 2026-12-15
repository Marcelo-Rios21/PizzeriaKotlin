package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.viewmodel.EstadoSeleccionPedido

@Composable
fun PantallaPedidos(
    clientes: List<Cliente>,
    productos: List<Producto>,
    pedidos: List<Pedido>,
    seleccion: EstadoSeleccionPedido,
    mensaje: String?,
    errorSeleccion: String?,
    onSeleccionarCliente: (Int) -> Unit,
    onAgregarProducto: (Int) -> Unit,
    onQuitarProducto: (Int) -> Unit,
    onNotasChange: (String) -> Unit,
    onRegistrar: () -> Unit,
    onActualizar: (Int, EstadoPedido) -> Unit,
    onCancelar: (Int) -> Unit
) {
    var cancelarId by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    Column(Modifier.fillMaxSize()) {

        if (mensaje != null) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    mensaje,
                    Modifier.fillMaxWidth().padding(12.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f)
                .fillMaxWidth()
                .testTag("lista-pedidos"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Registrar pedido",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            item {
                Text(
                    "Selecciona un cliente",
                    style = MaterialTheme.typography.titleMedium
                )

                if (clientes.isEmpty()) {
                    Text("No hay clientes registrados.")
                }
            }

            items(clientes, key = { "cliente-${it.id}" }) { cliente ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = seleccion.clienteId == cliente.id,
                        onClick = { onSeleccionarCliente(cliente.id) },
                        modifier = Modifier.testTag("cliente-${cliente.id}")
                    )

                    Text("#${cliente.id} - ${cliente.nombre}")
                }
            }

            item {
                Text(
                    "Productos y cantidades",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(productos, key = { "producto-${it.id}" }) { producto ->
                val cantidad =
                    seleccion.productoIds.count { it == producto.id }

                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(producto.nombre)
                            Text("${producto.precio} CLP")
                        }

                        TextButton(
                            enabled = cantidad > 0,
                            onClick = { onQuitarProducto(producto.id) },
                            modifier = Modifier.testTag(
                                "quitar-producto-${producto.id}"
                            )
                        ) {
                            Text("-")
                        }

                        Text(cantidad.toString())

                        TextButton(
                            onClick = { onAgregarProducto(producto.id) },
                            modifier = Modifier.testTag(
                                "agregar-producto-${producto.id}"
                            )
                        ) {
                            Text("+")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = seleccion.notas,
                    onValueChange = onNotasChange,
                    label = { Text("Observaciones (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                        .testTag("notas-pedido")
                )
            }

            item {
                val subtotal = seleccion.productoIds.sumOf { id ->
                    productos.firstOrNull { it.id == id }?.precio ?: 0.0
                }

                Text("Subtotal: $subtotal CLP")

                if (errorSeleccion != null) {
                    Text(
                        errorSeleccion,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("validacion-pedido")
                    )
                }

                Button(
                    enabled = errorSeleccion == null,
                    onClick = onRegistrar,
                    modifier = Modifier.fillMaxWidth()
                        .testTag("confirmar-pedido")
                ) {
                    Text("Confirmar pedido")
                }
            }

            item {
                HorizontalDivider()

                Text(
                    "Pedidos registrados",
                    style = MaterialTheme.typography.titleLarge
                )

                if (pedidos.isEmpty()) {
                    Text("No hay pedidos registrados.")
                }
            }

            items(pedidos, key = { "pedido-${it.id}" }) { pedido ->
                Card(
                    Modifier.fillMaxWidth()
                        .testTag("pedido-${pedido.id}")
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Pedido #${pedido.id}",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(pedido.cliente.nombre)
                        Text("Estado: ${pedido.estado.etiqueta}")
                        Text("Total: ${pedido.calcularTotal()} CLP")

                        pedido.productos.groupBy { it.id }
                            .values.forEach { grupo ->
                                Text(
                                    "${grupo.size} x ${grupo.first().nombre}"
                                )
                            }

                        pedido.notas?.let {
                            Text("Observaciones: $it")
                        }

                        pedido.estado.transicionesPermitidas()
                            .filter { it != EstadoPedido.CANCELADO }
                            .forEach { destino ->
                                FilledTonalButton(
                                    onClick = {
                                        onActualizar(pedido.id, destino)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                        .testTag(
                                            "estado-${pedido.id}-${destino.name}"
                                        )
                                ) {
                                    Text(destino.etiqueta)
                                }
                            }

                        if (pedido.estado.permiteTransicion(
                            EstadoPedido.CANCELADO
                        )) {
                            OutlinedButton(
                                onClick = { cancelarId = pedido.id },
                                modifier = Modifier.fillMaxWidth()
                                    .testTag("cancelar-${pedido.id}")
                            ) {
                                Text("Cancelar pedido")
                            }
                        }
                    }
                }
            }
        }
    }

    cancelarId?.let { id ->
        AlertDialog(
            onDismissRequest = { cancelarId = null },
            title = { Text("Cancelar pedido #$id") },
            text = {
                Text("El pedido se conservara como cancelado.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        cancelarId = null
                        onCancelar(id)
                    }
                ) {
                    Text("Confirmar cancelacion")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelarId = null }) {
                    Text("Volver")
                }
            }
        )
    }
}
