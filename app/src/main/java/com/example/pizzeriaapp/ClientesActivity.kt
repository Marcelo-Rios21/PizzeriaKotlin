package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaapp.di.PizzeriaViewModelFactory
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.view.*
import com.example.pizzeriaapp.viewmodel.*

class ClientesActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = PizzeriaViewModelFactory(
            (application as PizzeriaApplication).repositorio
        )

        val vm = ViewModelProvider(this, factory)[
            RegistroViewModel::class.java
        ]

        setContent {
            PizzeriaAppTheme {
                EstructuraPantalla(
                    titulo = "Clientes",
                    volver = { finish() }
                ) {
                    val estado by vm.cliente.observeAsState(EstadoCliente())
                    val clientes by vm.clientesRegistrados.collectAsState()

                    PantallaClientes(
                        estado = estado,
                        habilitado = true,
                        clientes = clientes,
                        onNombreChange = vm::cambiarNombre,
                        onDireccionChange = vm::cambiarDireccion,
                        onTelefonoChange = vm::cambiarTelefono,
                        onCorreoChange = vm::cambiarCorreo,
                        onRegistrar = vm::registrarCliente
                    )
                }
            }
        }
    }
}
