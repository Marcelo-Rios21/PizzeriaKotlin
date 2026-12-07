package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.pizzeriaapp.viewmodel.EstadoCliente

@Composable
fun PantallaClientes(
    estado: EstadoCliente,
    habilitado: Boolean,
    onNombreChange: (String) -> Unit,
    onDireccionChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    ContenidoPantalla {
        Text(
            text = "Registrar cliente",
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

        Button(
            enabled = habilitado,
            onClick = onRegistrar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar cliente")
        }

        MensajePantalla(estado.mensaje)
    }
}
