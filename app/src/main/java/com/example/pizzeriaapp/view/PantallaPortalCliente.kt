package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.pizzeriaapp.repository.EstadoPromociones
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.EstadoPortal
import com.example.pizzeriaapp.viewmodel.formatearEntrega
import java.text.NumberFormat
import java.util.Locale

private fun montoPortal(monto: Double): String =
    NumberFormat.getNumberInstance(
        Locale.forLanguageTag("es-CL")
    ).apply {
        maximumFractionDigits = 2
    }.format(monto) + " CLP"

@Composable
fun PantallaPortalCliente(
    usuario: SesionUsuario,
    estado: EstadoPortal,
    onCerrarSesion: () -> Unit,
    onReintentar: () -> Unit,
    promociones: EstadoPromociones = EstadoPromociones.SinAcceso,
    avisos: List<AvisoCliente> = emptyList(),
    notificacionesHabilitadas: Boolean = true,
    onConfigurarAvisos: () -> Unit = {},
    onReintentarPromociones: () -> Unit = {}
) {
    var seccion by rememberSaveable(
        usuario.uid, usuario.clienteId
    ) {
        mutableStateOf("En curso")
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Cuenta de cliente",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(usuario.correo)

        OutlinedButton(
            onClick = onCerrarSesion,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cerrar sesion")
        }

        HorizontalDivider()

        if (
            usuario.clienteId != null &&
            !notificacionesHabilitadas
        ) {
            TextButton(onClick = onConfigurarAvisos) {
                Text("Activar notificaciones")
            }
        }

        if (usuario.clienteId != null) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "En curso", "Historial",
                    "Avisos", "Promociones"
                ).forEach { opcion ->
                    FilterChip(
                        selected = seccion == opcion,
                        onClick = { seccion = opcion },
                        label = { Text(opcion) }
                    )
                }
            }
        }

        if (usuario.clienteId != null && seccion == "Avisos") {
            BandejaCliente(
                avisos,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        if (usuario.clienteId != null && seccion == "Promociones") {
            PromocionesCliente(
                uid = usuario.uid,
                estado = promociones,
                reintentar = onReintentarPromociones,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        when (estado) {
            EstadoPortal.SinVinculo -> {
                Text("Tu cuenta aun no esta vinculada a un cliente.")
                Text("Contacta al personal de la pizzeria.")
            }

            EstadoPortal.Cargando,
            EstadoPortal.SinAcceso -> {
                if (usuario.clienteId == null) {
                    Text("Tu cuenta aun no esta vinculada a un cliente.")
                } else {
                    CircularProgressIndicator()
                    Text("Consultando tus pedidos...")
                }
            }

            is EstadoPortal.Error -> {
                Text(
                    estado.mensaje,
                    color = MaterialTheme.colorScheme.error
                )

                Button(onClick = onReintentar) {
                    Text("Reintentar")
                }
            }

            is EstadoPortal.Disponible -> {
                if (
                    estado.uid != usuario.uid ||
                    estado.clienteId != usuario.clienteId
                ) {
                    CircularProgressIndicator()
                } else {

                    val visibles = estado.pedidos.filter {
                        if (seccion == "Historial") !it.estaEnCurso()
                        else it.estaEnCurso()
                    }

                    if (visibles.isEmpty()) {
                        Text(
                            if (seccion == "Historial")
                                "No tienes pedidos anteriores."
                            else "No tienes pedidos en curso."
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibles, key = { it.id }) { pedido ->
                            TarjetaPedidoPortal(pedido)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaPedidoPortal(pedido: PedidoPortal) {
    var expandido by rememberSaveable {
        mutableStateOf(false)
    }

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Pedido #${pedido.id}",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                if (pedido.archivado) "Archivado"
                else pedido.estado.etiqueta,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )

            Text("Fecha: ${pedido.fecha}")
            Text("Total: ${montoPortal(pedido.total)}")

            pedido.entregaEstimadaMillis?.let {
                Text("Entrega estimada: ${formatearEntrega(it)}")
            }

            pedido.preferenciasEntrega?.let {
                Text("Preferencias: $it")
            }

            HorizontalDivider()

            pedido.productos.forEach { linea ->
                Text(
                    "${linea.cantidad} x ${linea.nombre} - ${linea.tamano}"
                )

                if (linea.ingredientes.isNotEmpty()) {
                    Text(
                        linea.ingredientes.keys.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            TextButton(onClick = { expandido = !expandido }) {
                Text(
                    if (expandido) "Ocultar seguimiento"
                    else "Ver seguimiento"
                )
            }

            if (expandido) {
                if (pedido.actividad.isEmpty()) {
                    Text("No hay actividades historicas disponibles.")
                }

                pedido.actividad.asReversed().forEach { evento ->
                    HorizontalDivider()

                    Text(
                        formatearEntrega(evento.fechaHora),
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(evento.detalle)
                }
            }
        }
    }
}
