package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.repository.EstadoPromociones
import com.example.pizzeriaapp.viewmodel.FormularioPromocion
import com.example.pizzeriaapp.viewmodel.formatearEntrega

@Composable
fun PantallaPromociones(
    estado: EstadoPromociones,
    formulario: FormularioPromocion,
    ocupado: Boolean,
    mensaje: String?,
    onTitulo: (String) -> Unit,
    onMensaje: (String) -> Unit,
    onDias: (String) -> Unit,
    onPublicar: () -> Unit,
    onDesactivar: (String) -> Unit,
    onReintentar: () -> Unit
) {
    var pendiente by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    ContenidoPantalla {
        Text(
            "Publicar promocion",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = formulario.titulo,
            onValueChange = onTitulo,
            label = { Text("Titulo") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = formulario.mensaje,
            onValueChange = onMensaje,
            label = { Text("Mensaje de la promocion") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = formulario.dias,
            onValueChange = onDias,
            label = { Text("Dias de vigencia") },
            supportingText = { Text("Entre 1 y 30 dias") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = onPublicar,
            enabled = !ocupado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Publicar promocion")
        }

        MensajePantalla(mensaje)

        HorizontalDivider()

        Text(
            "Promociones registradas",
            style = MaterialTheme.typography.titleLarge
        )

        when (estado) {
            EstadoPromociones.SinAcceso,
            EstadoPromociones.Cargando -> {
                CircularProgressIndicator()
            }

            is EstadoPromociones.Error -> {
                Text(estado.mensaje)
                TextButton(onClick = onReintentar) {
                    Text("Reintentar")
                }
            }

            is EstadoPromociones.Disponible -> {
                if (estado.promociones.isEmpty()) {
                    Text("No hay promociones registradas.")
                }

                estado.promociones.forEach { promocion ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                promocion.titulo,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(promocion.mensaje)

                            Text(
                                "Vigencia hasta: " +
                                    formatearEntrega(promocion.finMillis)
                            )

                            Text(
                                when {
                                    !promocion.activa -> "Desactivada"
                                    promocion.vigente(
                                        System.currentTimeMillis()
                                    ) -> "Vigente"
                                    else -> "Fuera de vigencia"
                                }
                            )

                            if (promocion.activa) {
                                OutlinedButton(
                                    onClick = { pendiente = promocion.id },
                                    enabled = !ocupado
                                ) {
                                    Text("Desactivar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendiente?.let { id ->
        AlertDialog(
            onDismissRequest = { pendiente = null },
            title = { Text("Desactivar promocion") },
            text = {
                Text("La promocion dejara de aparecer como vigente.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendiente = null
                        onDesactivar(id)
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendiente = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
