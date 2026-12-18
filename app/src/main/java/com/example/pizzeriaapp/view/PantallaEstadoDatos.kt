package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pizzeriaapp.repository.EstadoDatos

@Composable
fun PantallaEstadoDatos(
    estado: EstadoDatos,
    onSalir: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (estado == EstadoDatos.ERROR) {
            Text("No fue posible cargar los datos.")
            Spacer(Modifier.height(8.dp))
            Text("Vuelve a iniciar sesion para reintentar.")
        } else {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text("Sincronizando datos...")
        }

        Spacer(Modifier.height(16.dp))

        TextButton(onClick = onSalir) {
            Text("Volver al acceso")
        }
    }
}

@Composable
fun OperacionEnCurso(ocupado: Boolean) {
    if (ocupado) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            Card {
                Column(
                    Modifier.padding(32.dp),
                    horizontalAlignment =
                        Alignment.CenterHorizontally,
                    verticalArrangement =
                        Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Procesando...")
                }
            }
        }
    }
}
