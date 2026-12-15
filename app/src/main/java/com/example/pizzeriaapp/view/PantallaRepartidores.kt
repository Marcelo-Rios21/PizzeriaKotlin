package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.viewmodel.EstadoRepartidor

@Composable
fun PantallaRepartidores(
    estado: EstadoRepartidor,
    repartidores: List<Repartidor>,
    pedidos: List<Pedido>,
    onNombre: (String) -> Unit,
    onContacto: (String) -> Unit,
    onRegistrar: () -> Unit,
    onDespacho: (Int, EstadoPedido) -> Unit
) {
    ContenidoPantalla {

        Text(
            "Registrar repartidor",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            estado.nombre,
            onNombre,
            label = { Text("Nombre del repartidor") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            estado.contacto,
            onContacto,
            label = { Text("Contacto") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = onRegistrar,
            modifier = Modifier.fillMaxWidth(),
            enabled = estado.nombre.isNotBlank() &&
                estado.contacto.isNotBlank()
        ) {
            Text("Registrar repartidor")
        }

        MensajePantalla(estado.mensaje)

        Text(
            "Repartidores registrados",
            style = MaterialTheme.typography.titleLarge
        )

        if (repartidores.isEmpty()) {
            Text("No hay repartidores registrados.")
        }

        repartidores.forEach { repartidor ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(repartidor.nombre)
                    Text(repartidor.contacto)
                }
            }
        }

        HorizontalDivider()

        Text(
            "Gestion de despachos",
            style = MaterialTheme.typography.titleLarge
        )

        val despachos = pedidos.filter {
            it.estado == EstadoPedido.EN_PREPARACION ||
                it.estado == EstadoPedido.EN_CAMINO
        }

        if (despachos.isEmpty()) {
            Text("No hay despachos pendientes.")
        }

        despachos.forEach { pedido ->
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Pedido #${pedido.id}")
                    Text(pedido.cliente.nombre)
                    Text("Estado: ${pedido.estado.etiqueta}")

                    val destino = if (
                        pedido.estado == EstadoPedido.EN_PREPARACION
                    ) {
                        EstadoPedido.EN_CAMINO
                    } else {
                        EstadoPedido.ENTREGADO
                    }

                    Button(
                        onClick = {
                            onDespacho(pedido.id, destino)
                        },
                        modifier = Modifier.fillMaxWidth()
                            .testTag("despacho-${pedido.id}")
                    ) {
                        Text(destino.etiqueta)
                    }
                }
            }
        }
    }
}
