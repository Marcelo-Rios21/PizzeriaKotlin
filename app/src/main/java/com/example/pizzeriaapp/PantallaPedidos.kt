package com.example.pizzeriaapp

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun PantallaPedidos(viewModel: ResumenViewModel) {
    ContenidoPantalla {
        Text(
            text = "Registrar pedido",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            "Se utilizarán el último cliente y producto registrados."
        )

        Button(
            onClick = { viewModel.registrarPedido() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar pedido")
        }
    }
}
