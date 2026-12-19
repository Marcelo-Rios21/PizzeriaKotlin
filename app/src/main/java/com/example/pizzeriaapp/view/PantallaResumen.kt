package com.example.pizzeriaapp.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.model.ResumenPizzeria

@Composable
fun PantallaResumen(
    resumen: ResumenPizzeria,
    onClientes: () -> Unit,
    onProductos: () -> Unit,
    onPedidos: () -> Unit,
    onRepartidores: () -> Unit,
    onCerrarSesion: (() -> Unit)? = null,
    onSincronizarPortal: (() -> Unit)? = null,
    portalOcupado: Boolean = false,
    mensajePortal: String? = null,
    onPromociones: (() -> Unit)? = null
) {
    ContenidoPantalla {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_pizzeria),
                contentDescription = "Logo PizzeriaApp",
                modifier = Modifier.size(96.dp)
            )

            Text(
                "PizzeriaApp",
                style = MaterialTheme.typography.headlineMedium
            )

            Text("Gestion de pedidos y despachos")
        }

        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Resumen de registros",
                    style = MaterialTheme.typography.titleLarge
                )

                Text("Clientes registrados: ${resumen.totalClientes}")
                Text("Pedidos realizados: ${resumen.totalPedidos}")
                Text(
                    "Último cliente registrado: " +
                        (resumen.ultimoCliente ?: "Sin registros")
                )
            }
        }

        Text(
            "Administracion",
            style = MaterialTheme.typography.titleLarge
        )

        Button(onClientes, Modifier.fillMaxWidth()) {
            Text("Clientes")
        }

        Button(onProductos, Modifier.fillMaxWidth()) {
            Text("Productos")
        }

        Button(onPedidos, Modifier.fillMaxWidth()) {
            Text("Pedidos")
        }

        FilledTonalButton(onRepartidores, Modifier.fillMaxWidth()) {
            Text("Repartidores")
        }

        if (onPromociones != null) {
            FilledTonalButton(
                onClick = onPromociones,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Promociones")
            }
        }

        if (onSincronizarPortal != null) {
            OutlinedButton(
                onClick = onSincronizarPortal,
                enabled = !portalOcupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (portalOcupado) "Sincronizando portal..."
                    else "Sincronizar portal de clientes"
                )
            }

            MensajePantalla(mensajePortal)
        }

        if (onCerrarSesion != null) {
            OutlinedButton(
                onClick = onCerrarSesion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cerrar sesion")
            }
        }
    }
}
