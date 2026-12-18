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

class ProductosActivity : ActivityPersonal() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = PizzeriaViewModelFactory(
            (application as PizzeriaApplication).repositorio
        )

        val vm = ViewModelProvider(this, factory)[
            ConsultaViewModel::class.java
        ]

        setContent {
            ContenidoPersonal {
                val ocupado by vm.ocupado.collectAsState()
                OperacionEnCurso(ocupado)
                EstructuraPantalla(
                    titulo = "Productos",
                    volver = { finish() }
                ) {
                    val estado by vm.producto.observeAsState(EstadoProducto())
                    val productos by vm.productosRegistrados.collectAsState()

                    PantallaProductos(
                        estado = estado,
                        habilitado = true,
                        productos = productos,
                        onNombreChange = vm::cambiarNombre,
                        onPrecioChange = vm::cambiarPrecio,
                        onCategoriaChange = vm::cambiarCategoria,
                        onTamanoChange = vm::cambiarTamano,
                        onIngredientesChange = vm::cambiarIngredientes,
                        onEditar = vm::editarProducto,
                        onEliminar = vm::eliminarProducto,
                        onCancelarEdicion = vm::cancelarEdicion,
                        onRegistrar = vm::registrarProducto
                    )
                }
            }
        }
    }
}
