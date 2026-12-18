package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.viewmodel.formatearEntrega

@Composable
internal fun SelectorEstadoPedido(
    seleccionado: String?,
    onSeleccionar: (String?) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(onClick = { abierto = true }) {
            Text(
                "Estado: " + (
                    EstadoPedido.entries.firstOrNull {
                        it.name == seleccionado
                    }?.etiqueta ?: "Todos"
                )
            )
        }

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false }
        ) {
            DropdownMenuItem(
                text = { Text("Todos") },
                onClick = {
                    onSeleccionar(null)
                    abierto = false
                }
            )

            EstadoPedido.entries.forEach { estado ->
                DropdownMenuItem(
                    text = { Text(estado.etiqueta) },
                    onClick = {
                        onSeleccionar(estado.name)
                        abierto = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun SelectorRepartidor(
    pedido: Pedido,
    repartidores: List<Repartidor>,
    asignar: (Int) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }

    Text("Repartidor: ${pedido.repartidor?.nombre ?: "Sin asignar"}")

    val repartidorAsignado = pedido.repartidor

    if (repartidorAsignado != null && repartidores.none {
        it.posicion == repartidorAsignado.posicion
    }) {
        Text(
            "El repartidor ya no esta en el catalogo. Reasigna el pedido.",
            color = MaterialTheme.colorScheme.error
        )
    }

    Box {
        OutlinedButton(
            enabled = repartidores.isNotEmpty(),
            onClick = { abierto = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (pedido.repartidor == null) "Asignar repartidor"
                else "Cambiar repartidor"
            )
        }

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false }
        ) {
            repartidores.sortedBy { it.nombre.lowercase() }.forEach {
                repartidor ->
                DropdownMenuItem(
                    text = { Text("#${repartidor.posicion} - ${repartidor.nombre}") },
                    onClick = {
                        abierto = false
                        asignar(repartidor.posicion)
                    }
                )
            }
        }
    }
}

@Composable
internal fun HistorialPedido(pedido: Pedido) {
    var abierto by rememberSaveable { mutableStateOf(false) }

    OutlinedButton(
        onClick = { abierto = !abierto },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (abierto) "Ocultar historial" else "Ver historial")
    }

    if (abierto) {
        if (pedido.historial.isEmpty()) {
            Text("Sin actividades registradas antes de esta actualizacion.")
        }

        pedido.historial.asReversed().forEach { evento ->
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        evento.tipo.etiqueta,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(formatearEntrega(evento.fechaHora))
                    Text(evento.detalle)
                    Text(
                        "Usuario: ${evento.actorUid}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
