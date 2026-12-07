package com.example.pizzeriaapp.view

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.pizzeriaapp.model.ResumenPizzeria

@Composable
fun PantallaResumen(
    resumen: ResumenPizzeria,
    mensaje: String?,
    modifier: Modifier = Modifier
) {
    ContenidoPantalla(modifier) {
        Text(
            text = "Bienvenidos a la mejor pizzería de la ciudad"
        )

        Text(
            text = "Resumen de registros",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = "Clientes registrados: ${resumen.totalClientes}"
        )

        Text(
            text = "Pedidos realizados: ${resumen.totalPedidos}"
        )

        Text(
            text = "Último cliente registrado: " +
                (resumen.ultimoCliente ?: "Sin registros")
        )

        MensajePantalla(mensaje)
    }
}
