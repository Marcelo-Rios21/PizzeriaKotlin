package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaapp.di.PizzeriaViewModelFactory
import com.example.pizzeriaapp.view.*
import com.example.pizzeriaapp.viewmodel.*

class RepartidoresActivity : ActivityPersonal() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = PizzeriaViewModelFactory(
            (application as PizzeriaApplication).repositorio
        )

        val vm = ViewModelProvider(this, factory)[
            RepartidoresViewModel::class.java
        ]

        setContent {
            ContenidoPersonal {
                val ocupado by vm.ocupado.collectAsState()
                OperacionEnCurso(ocupado)
                EstructuraPantalla(
                    titulo = "Repartidores",
                    volver = { finish() }
                ) {
                    val estado by vm.estado.observeAsState(EstadoRepartidor())
                    val repartidores by vm.repartidoresRegistrados.collectAsState()
                    val pedidos by vm.pedidosRegistrados.collectAsState()

                    PantallaRepartidores(
                        estado = estado,
                        repartidores = repartidores,
                        pedidos = pedidos,
                        onNombre = vm::cambiarNombre,
                        onContacto = vm::cambiarContacto,
                        onEditar = vm::editarRepartidor,
                        onEliminar = vm::eliminarRepartidor,
                        onCancelarEdicion = vm::cancelarEdicion,
                        onRegistrar = vm::registrarRepartidor,
                        onDespacho = vm::actualizarDespacho,
                        onAsignar = vm::asignarRepartidor
                    )
                }
            }
        }
    }
}
