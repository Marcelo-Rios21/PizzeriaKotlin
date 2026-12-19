package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedButton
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
    onEditar: (Repartidor) -> Unit,
    onEliminar: (Int) -> Unit,
    onCancelarEdicion: () -> Unit,
    onRegistrar: () -> Unit,
    onDespacho: (Int, EstadoPedido) -> Unit,
    onAsignar: (Int, Int) -> Unit
) {
    val desplazamiento = rememberScrollState()

    LaunchedEffect(estado.idEdicion) {
        if (estado.idEdicion != null) {
            desplazamiento.animateScrollTo(0)
        }
    }

    var pendiente by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    ContenidoPantalla(desplazamiento = desplazamiento) {

        Text(
            if (estado.idEdicion == null)
                "Registrar repartidor" else "Editar repartidor",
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
            Text(if (estado.idEdicion == null)
                "Registrar repartidor"
            else "Guardar cambios")
        }

        if (estado.idEdicion != null) {
            Text("Editando registro #${estado.idEdicion}")

            OutlinedButton(
                onClick = onCancelarEdicion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar edicion")
            }
        }

        MensajePantalla(estado.mensaje)

        Text(
            "Repartidores registrados",
            style = MaterialTheme.typography.titleLarge
        )

        val (consulta, descendente) = FiltroCatalogo()

        val visibles = remember(repartidores, consulta, descendente) {
            val filtrados = repartidores.filter {
                it.nombre.contains(consulta, ignoreCase = true) ||
                    it.contacto.contains(consulta, ignoreCase = true)
            }

            if (descendente) {
                filtrados.sortedByDescending { it.nombre.lowercase() }
            } else {
                filtrados.sortedBy { it.nombre.lowercase() }
            }
        }

        repartidores.firstOrNull {
            it.posicion == pendiente
        }?.let { repartidor ->
            ConfirmarEliminacion(
                nombre = repartidor.nombre,
                cancelar = { pendiente = null },
                confirmar = {
                    pendiente = null
                    onEliminar(repartidor.posicion)
                }
            )
        }

        if (visibles.isEmpty()) {
            Text(if (repartidores.isEmpty()) "No hay repartidores registrados."
                else "No hay coincidencias.")
        }

        visibles.forEach { repartidor ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(repartidor.nombre)
                    Text(repartidor.contacto)

                    AccionesCatalogo(
                        editar = { onEditar(repartidor) },
                        eliminar = { pendiente = repartidor.posicion }
                    )
                }
            }
        }

        HorizontalDivider()

        Text(
            "Gestion de despachos",
            style = MaterialTheme.typography.titleLarge
        )

        val despachos = remember(pedidos) {
            pedidos.filter {
                it.estado == EstadoPedido.PENDIENTE ||
                    it.estado == EstadoPedido.EN_PREPARACION ||
                    it.estado == EstadoPedido.EN_CAMINO
            }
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

                    SelectorRepartidor(
                        pedido = pedido,
                        repartidores = repartidores,
                        asignar = { onAsignar(pedido.id, it) }
                    )

                    val destino = if (
                        pedido.estado == EstadoPedido.EN_PREPARACION
                    ) {
                        EstadoPedido.EN_CAMINO
                    } else {
                        EstadoPedido.ENTREGADO
                    }

                    val faltaRepartidor =
                        pedido.estado != EstadoPedido.PENDIENTE &&
                            pedido.faltaRepartidorPara(destino)

                    if (faltaRepartidor) {
                        Text(
                            "Debes asignar un repartidor antes de continuar el despacho.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            onDespacho(pedido.id, destino)
                        },
                        modifier = Modifier.fillMaxWidth()
                            .testTag("despacho-${pedido.id}"),
                        enabled = pedido.estado != EstadoPedido.PENDIENTE && !faltaRepartidor
                    ) {
                        Text(destino.etiqueta)
                    }
                }
            }
        }
    }
}
