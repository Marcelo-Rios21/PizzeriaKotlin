package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.model.AvisoCliente
import com.example.pizzeriaapp.repository.EstadoPromociones
import com.example.pizzeriaapp.viewmodel.formatearEntrega
import kotlinx.coroutines.delay

@Composable
internal fun BandejaCliente(
    avisos: List<AvisoCliente>,
    modifier: Modifier = Modifier
) {
    if (avisos.isEmpty()) {
        Text("Todavia no tienes avisos.")
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(avisos, key = { it.clave }) { aviso ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            aviso.titulo,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(aviso.mensaje)
                        Text(
                            formatearEntrega(aviso.fechaHora),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PromocionesCliente(
    uid: String,
    estado: EstadoPromociones,
    reintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var ahora by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(Unit) {
        while (true) {
            ahora = System.currentTimeMillis()
            delay(30000L)
        }
    }

    when (estado) {
        EstadoPromociones.SinAcceso,
        EstadoPromociones.Cargando -> {
            CircularProgressIndicator()
        }

        is EstadoPromociones.Error -> {
            Text(estado.mensaje)
            TextButton(onClick = reintentar) {
                Text("Reintentar")
            }
        }

        is EstadoPromociones.Disponible -> {
            if (estado.uid != uid) {
                CircularProgressIndicator()
            } else {
                val vigentes = estado.promociones.filter {
                    it.vigente(ahora)
                }

                if (vigentes.isEmpty()) {
                    Text("No hay promociones vigentes.")
                } else {
                    LazyColumn(
                        modifier = modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(vigentes, key = { it.id }) { promocion ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(
                                    Modifier.padding(16.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        promocion.titulo,
                                        style = MaterialTheme.typography.titleLarge
                                    )

                                    Text(promocion.mensaje)

                                    Text(
                                        "Valida hasta: " +
                                            formatearEntrega(
                                                promocion.finMillis
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
