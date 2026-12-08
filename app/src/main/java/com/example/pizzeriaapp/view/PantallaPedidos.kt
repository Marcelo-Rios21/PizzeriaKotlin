package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun PantallaPedidos(
    mensaje: String?,
    habilitado: Boolean,
    onRegistrar: () -> Unit
) {
    ContenidoPantalla {
        Text(
            text = "Registrar pedido",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = "Se utilizarán el último cliente y producto registrados."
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
