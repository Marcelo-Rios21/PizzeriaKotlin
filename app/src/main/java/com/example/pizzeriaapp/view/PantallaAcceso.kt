package com.example.pizzeriaapp.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.viewmodel.EstadoAcceso

@Composable
fun PantallaAcceso(
    estado: EstadoAcceso,
    mensajeSesion: String?,
    onCorreo: (String) -> Unit,
    onClave: (String) -> Unit,
    onIngresar: () -> Unit,
    onRecuperar: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_pizzeria),
                contentDescription = "Logo PizzeriaApp",
                modifier = Modifier.size(100.dp)
            )

            Text(
                "PizzeriaApp",
                style = MaterialTheme.typography.headlineMedium
            )

            Text("Iniciar sesion")

            OutlinedTextField(
                value = estado.correo,
                onValueChange = onCorreo,
                label = { Text("Correo electronico") },
                singleLine = true,
                enabled = !estado.ocupado,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("correo-acceso")
            )

            OutlinedTextField(
                value = estado.clave,
                onValueChange = onClave,
                label = { Text("Contrasena") },
                singleLine = true,
                enabled = !estado.ocupado,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clave-acceso")
            )

            Button(
                onClick = onIngresar,
                enabled = !estado.ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ingresar")
            }

            TextButton(
                onClick = onRecuperar,
                enabled = !estado.ocupado
            ) {
                Text("Recuperar contrasena")
            }

            if (estado.ocupado) {
                CircularProgressIndicator()
            }

            val mensaje = estado.mensaje ?: mensajeSesion

            if (mensaje != null) {
                Text(
                    mensaje,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun PantallaVerificando(
    onCancelar: () -> Unit
) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()

        Spacer(Modifier.height(16.dp))

        Text("Verificando autorizacion...")

        TextButton(onClick = onCancelar) {
            Text("Volver al acceso")
        }
    }
}
