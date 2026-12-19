package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import java.time.LocalDate
import com.example.pizzeriaapp.viewmodel.formatearEntrega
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
    archivados: List<Pedido>,
    seleccion: EstadoSeleccionPedido,
    mensaje: String?,
    errorSeleccion: String?,
    onSeleccionarCliente: (Int) -> Unit,
    onAgregarProducto: (Int) -> Unit,
    onQuitarProducto: (Int) -> Unit,
    onNotasChange: (String) -> Unit,
    onRegistrar: () -> Unit,
    onActualizar: (Int, EstadoPedido) -> Unit,
    onCancelar: (Int) -> Unit,
    onEditar: (Pedido) -> Unit,
    onCancelarEdicion: () -> Unit,
    onEliminar: (Int) -> Unit,
    onPreferenciasChange: (String) -> Unit,
    onEntregaChange: (String) -> Unit
) {
    var cancelarId by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var eliminarId by rememberSaveable { mutableStateOf<Int?>(null) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var estadoFiltro by rememberSaveable { mutableStateOf<String?>(null) }
    var fechaFiltro by rememberSaveable { mutableStateOf("") }
    var verArchivados by rememberSaveable { mutableStateOf(false) }
    var recientes by rememberSaveable { mutableStateOf(true) }

    val desplazamiento = rememberLazyListState()

    LaunchedEffect(seleccion.idEdicion) {
        if (seleccion.idEdicion != null) {
            desplazamiento.animateScrollToItem(0)
        }
    }

    val fechaBuscada = remember(fechaFiltro) {
        runCatching {
            LocalDate.parse(fechaFiltro.trim())
        }.getOrNull()
    }

    val listaBase = if (verArchivados) archivados else pedidos

    val visibles = remember(
        listaBase, busqueda, estadoFiltro, fechaFiltro, recientes
    ) {
        val consulta = busqueda.trim()

        val resultado = listaBase.filter { pedido ->
            val coincideEstado =
                estadoFiltro == null || pedido.estado.name == estadoFiltro

            val coincideFecha =
                fechaFiltro.isBlank() || pedido.fecha == fechaBuscada

            if (!coincideEstado || !coincideFecha) {
                false
            } else if (consulta.isEmpty()) {
                true
            } else {
                val campos = listOf(
                    pedido.id.toString(),
                    pedido.cliente.nombre,
                    pedido.cliente.telefono,
                    pedido.repartidor?.nombre.orEmpty(),
                    pedido.notas.orEmpty(),
                    pedido.preferenciasEntrega.orEmpty()
                )

                campos.any {
                    it.contains(consulta, ignoreCase = true)
                } || pedido.productos.any {
                    it.nombre.contains(consulta, ignoreCase = true)
                }
            }
        }

        if (recientes) {
            resultado.sortedByDescending { it.id }
        } else {
            resultado.sortedBy { it.id }
        }
    }

    Column(Modifier.fillMaxSize()) {

        MensajePantalla(mensaje)

        LazyColumn(
            state = desplazamiento,
            modifier = Modifier.weight(1f)
                .fillMaxWidth()
                .testTag("lista-pedidos"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    if (seleccion.idEdicion == null)
                        "Registrar pedido"
                    else "Editar pedido #${seleccion.idEdicion}",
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
                            Text("${producto.categoria} - ${producto.tamano}")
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
                OutlinedTextField(
                    value = seleccion.preferenciasEntrega,
                    onValueChange = onPreferenciasChange,
                    label = { Text("Preferencias de entrega") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = seleccion.entregaEstimada,
                    onValueChange = onEntregaChange,
                    label = { Text("Entrega estimada (opcional)") },
                    supportingText = { Text("AAAA-MM-DD HH:mm") },
                    modifier = Modifier.fillMaxWidth()
                )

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
                    Text(
                        if (seleccion.idEdicion == null)
                            "Confirmar pedido"
                        else "Guardar cambios"
                    )
                }
            }

            if (seleccion.idEdicion != null) {
                item {
                    OutlinedButton(
                        onClick = onCancelarEdicion,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancelar edicion")
                    }
                }
            }

            item {
                HorizontalDivider()

                Text(
                    if (verArchivados) "Pedidos archivados"
                    else "Pedidos registrados",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = { Text("Buscar pedido, cliente o repartidor") },
                    modifier = Modifier.fillMaxWidth()
                )

                SelectorEstadoPedido(estadoFiltro) {
                    estadoFiltro = it
                }

                OutlinedTextField(
                    value = fechaFiltro,
                    onValueChange = { fechaFiltro = it },
                    label = { Text("Fecha del pedido (AAAA-MM-DD)") },
                    isError = fechaFiltro.isNotBlank() &&
                        fechaBuscada == null,
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(onClick = { recientes = !recientes }) {
                    Text(if (recientes) "Mas recientes" else "Mas antiguos")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = verArchivados,
                        onCheckedChange = { verArchivados = it }
                    )
                    Text("Mostrar archivados")
                }

                if (visibles.isEmpty()) {
                    Text(
                        if (listaBase.isEmpty()) "No hay pedidos registrados."
                        else "No hay coincidencias."
                    )
                }
            }

            items(visibles, key = { "pedido-${it.id}" }) { pedido ->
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
                        Text("Fecha: ${pedido.fecha}")
                        Text("Direccion: ${pedido.cliente.direccion}")
                        Text("Repartidor: ${pedido.repartidor?.nombre ?: "Sin asignar"}")

                        if (pedido.eliminado) {
                            Text("Pedido archivado")
                        }

                        pedido.preferenciasEntrega?.let {
                            Text("Entrega: $it")
                        }

                        pedido.entregaEstimadaMillis?.let {
                            Text("Entrega estimada: ${formatearEntrega(it)}")
                        }
                        Text("Estado: ${pedido.estado.etiqueta}")
                        Text("Total: ${pedido.calcularTotal()} CLP")

                        val gruposProductos = remember(pedido.productos) {
                            pedido.productos.groupBy { it.id }.values.toList()
                        }

                        gruposProductos.forEach { grupo ->
                                Text(
                                    "${grupo.size} x ${grupo.first().nombre} (${grupo.first().tamano})"
                                )

                                val ingredientes = grupo.first()
                                    .ingredientes.keys.sorted()
                                    .joinToString(", ")

                                if (ingredientes.isNotEmpty()) {
                                    Text(
                                        "Ingredientes: $ingredientes",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                        pedido.notas?.let {
                            Text("Observaciones: $it")
                        }

                        HistorialPedido(pedido)

                        if (!pedido.eliminado &&
                            pedido.estado == EstadoPedido.PENDIENTE) {
                            OutlinedButton(
                                onClick = { onEditar(pedido) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Editar pedido")
                            }
                        }

                        if (pedido.puedeEliminarse()) {
                            OutlinedButton(
                                onClick = { eliminarId = pedido.id },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Eliminar pedido")
                            }
                        }

                        (if (pedido.eliminado) emptySet<EstadoPedido>()
                        else pedido.estado.transicionesPermitidas())
                            .filter { it != EstadoPedido.CANCELADO }
                            .forEach { destino ->
                                val faltaRepartidor =
                                    pedido.faltaRepartidorPara(destino)

                                if (faltaRepartidor) {
                                    Text(
                                        "Debes asignar un repartidor desde Repartidores.",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                FilledTonalButton(
                                    enabled = !faltaRepartidor,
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

                        if (!pedido.eliminado && pedido.estado.permiteTransicion(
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

    eliminarId?.let { id ->
        ConfirmarEliminacion(
            nombre = "Pedido #$id",
            cancelar = { eliminarId = null },
            confirmar = {
                eliminarId = null
                onEliminar(id)
            }
        )
    }
}
