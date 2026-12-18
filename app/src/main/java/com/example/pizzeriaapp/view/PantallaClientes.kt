package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Modifier
import com.example.pizzeriaapp.viewmodel.EstadoCliente
import com.example.pizzeriaapp.model.Cliente
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

@Composable
fun PantallaClientes(
    estado: EstadoCliente,
    clientes: List<Cliente>,
    habilitado: Boolean,
    onNombreChange: (String) -> Unit,
    onDireccionChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onPreferenciasChange: (String) -> Unit,
    onEditar: (Cliente) -> Unit,
    onEliminar: (Int) -> Unit,
    onCancelarEdicion: () -> Unit,
    onRegistrar: () -> Unit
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
            text = if (estado.idEdicion == null)
                "Registrar cliente" else "Editar cliente",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = estado.nombre,
            onValueChange = onNombreChange,
            label = { Text("Nombre") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.direccion,
            onValueChange = onDireccionChange,
            label = { Text("Dirección") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.telefono,
            onValueChange = onTelefonoChange,
            label = { Text("Teléfono") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.correo,
            onValueChange = onCorreoChange,
            label = { Text("Correo") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.preferenciasCompra,
            onValueChange = onPreferenciasChange,
            label = { Text("Preferencias de compra") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = habilitado,
            onClick = onRegistrar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (estado.idEdicion == null)
                "Registrar cliente"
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
            "Clientes registrados",
            style = MaterialTheme.typography.titleLarge
        )

        val (consulta, descendente) = FiltroCatalogo()

        val filtrados = clientes.filter {
            listOf(
                it.nombre, it.correo, it.telefono,
                it.direccion, it.preferenciasCompra
            ).any { valor -> valor.contains(consulta, ignoreCase = true) }
        }.sortedBy { it.nombre.lowercase() }

        val visibles = if (descendente) filtrados.reversed() else filtrados

        clientes.firstOrNull { it.id == pendiente }?.let { cliente ->
            ConfirmarEliminacion(
                nombre = cliente.nombre,
                cancelar = { pendiente = null },
                confirmar = {
                    pendiente = null
                    onEliminar(cliente.id)
                }
            )
        }

        if (visibles.isEmpty()) {
            Text(if (clientes.isEmpty()) "No hay clientes registrados."
                else "No hay coincidencias.")
        }

        visibles.forEach { cliente ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("#${cliente.id} - ${cliente.nombre}")
                    Text(cliente.direccion)
                    Text(cliente.telefono)
                    Text(cliente.correo)

                    if (cliente.preferenciasCompra.isNotBlank()) {
                        Text("Preferencias: ${cliente.preferenciasCompra}")
                    }

                    AccionesCatalogo(
                        editar = { onEditar(cliente) },
                        eliminar = { pendiente = cliente.id }
                    )
                }
            }
        }
    }
}
