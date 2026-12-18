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

class PedidosActivity : ActivityPersonal() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = PizzeriaViewModelFactory(
            (application as PizzeriaApplication).repositorio
        )

        val vm = ViewModelProvider(this, factory)[
            PedidosViewModel::class.java
        ]

        setContent {
            ContenidoPersonal {
                val ocupado by vm.ocupado.collectAsState()
                OperacionEnCurso(ocupado)
                EstructuraPantalla(
                    titulo = "Pedidos",
                    volver = { finish() }
                ) {
                    val clientes by vm.clientesRegistrados.collectAsState()
                    val productos by vm.productosRegistrados.collectAsState()
                    val pedidos by vm.pedidosRegistrados.collectAsState()
                    val archivados by vm.pedidosArchivados.collectAsState()
                    val seleccion by vm.seleccionPedido.observeAsState(
                        EstadoSeleccionPedido()
                    )
                    val mensaje by vm.mensajePedido.observeAsState()

                    PantallaPedidos(
                        clientes = clientes,
                        productos = productos,
                        pedidos = pedidos,
                        archivados = archivados,
                        seleccion = seleccion,
                        mensaje = mensaje,
                        errorSeleccion = validarSeleccionPedido(
                            seleccion, clientes, productos
                        ),
                        onSeleccionarCliente = vm::seleccionarCliente,
                        onAgregarProducto = vm::agregarProducto,
                        onQuitarProducto = vm::quitarProducto,
                        onNotasChange = vm::cambiarNotas,
                        onRegistrar = vm::registrarPedido,
                        onActualizar = vm::actualizarEstado,
                        onCancelar = vm::cancelarPedido,
                        onEditar = vm::editarPedido,
                        onCancelarEdicion = vm::cancelarEdicion,
                        onEliminar = vm::eliminarPedido,
                        onPreferenciasChange = vm::cambiarPreferencias,
                        onEntregaChange = vm::cambiarEntrega
                    )
                }
            }
        }
    }
}
