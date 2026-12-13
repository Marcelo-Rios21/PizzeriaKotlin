package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.local.RegistroPizzeria
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PizzeriaRepositorioLocal :
    ResumenRepositorio,
    RegistroRepositorio,
    ProductoRepositorio,
    PedidoRepositorio {

    private val registro = RegistroPizzeria()
    private val bloqueo = Any()

    private val _resumen = MutableStateFlow(
        registro.resumen()
    )

    override val resumen: StateFlow<ResumenPizzeria> =
        _resumen.asStateFlow()

    private val _clientes =
        MutableStateFlow<List<Cliente>>(emptyList())

    override val clientesRegistrados: StateFlow<List<Cliente>> =
        _clientes.asStateFlow()

    private val _productos =
        MutableStateFlow<List<Producto>>(emptyList())

    override val productosRegistrados: StateFlow<List<Producto>> =
        _productos.asStateFlow()

    override fun registrarCliente(cliente: Cliente) {
        synchronized(bloqueo) {
            registro.registrarCliente(cliente)
            _clientes.value = registro.listarClientes()
            actualizarResumen()
        }
    }

    override fun registrarProducto(producto: Producto) {
        synchronized(bloqueo) {
            registro.registrarProducto(producto)
            _productos.value = registro.listarProductos()
        }
    }

    override fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        fecha: LocalDate
    ): Pedido {
        return synchronized(bloqueo) {
            val pedido = registro.registrarPedido(
                clienteId = clienteId,
                productoIds = productoIds,
                notas = notas,
                fecha = fecha
            )

            actualizarResumen()
            pedido
        }
    }

    override fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido = synchronized(bloqueo) {
        registro.actualizarEstadoPedido(
            pedidoId,
            nuevoEstado
        )
    }

    private fun actualizarResumen() {
        _resumen.value = registro.resumen()
    }
}
