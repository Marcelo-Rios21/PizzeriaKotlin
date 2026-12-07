package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.ResumenPizzeria

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PantallaResumen(
    viewModel: ResumenViewModel,
    totalEjemplo: Int,
    modifier: Modifier = Modifier
) {
    val resumen by viewModel.resumen.observeAsState(
        ResumenPizzeria(0, 0, null)
    )

    ContenidoPantalla(modifier) {
        Greeting("Android")

        Text(
            text = "Resumen de registros",
            style = MaterialTheme.typography.titleLarge
        )

        Text("Clientes registrados: ${resumen.totalClientes}")
        Text("Pedidos realizados: ${resumen.totalPedidos}")

        Text(
            "Último cliente registrado: " +
                (resumen.ultimoCliente ?: "Sin registros")
        )

        Text("Total de ejemplo: $totalEjemplo CLP")
    }
}

@Composable
internal fun ContenidoPantalla(
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = contenido
    )
}
