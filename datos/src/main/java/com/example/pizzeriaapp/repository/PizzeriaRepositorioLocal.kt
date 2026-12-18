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

class PizzeriaRepositorioLocal : PizzeriaRepositorio {

    override val estadoDatos =
        MutableStateFlow(EstadoDatos.DISPONIBLE).asStateFlow()

    private val registro = RegistroPizzeria()
    private val bloqueo = Any()

    private val _repartidores = MutableStateFlow<
        List<com.example.pizzeriaapp.model.Repartidor>
    >(emptyList())

    override val repartidoresRegistrados =
        _repartidores.asStateFlow()

    override suspend fun registrarRepartidor(
        repartidor: com.example.pizzeriaapp.model.Repartidor
    ) {
        synchronized(bloqueo) {
            require(
                repartidor.nombre.isNotBlank() &&
                    repartidor.contacto.isNotBlank()
            ) {
                "Completa los datos del repartidor."
            }

            _repartidores.value =
                java.util.Collections.unmodifiableList(
                    _repartidores.value + repartidor
                )
        }
    }

    private val _pedidos = MutableStateFlow(
        registro.listarPedidos()
    )

    override val pedidosRegistrados: StateFlow<List<Pedido>> =
        _pedidos.asStateFlow()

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

    override suspend fun registrarCliente(cliente: Cliente) {
        synchronized(bloqueo) {
            registro.registrarCliente(cliente)
            _clientes.value = registro.listarClientes()
            actualizarResumen()
        }
    }

    override suspend fun registrarProducto(producto: Producto) {
        synchronized(bloqueo) {
            registro.registrarProducto(producto)
            _productos.value = registro.listarProductos()
        }
    }

    override suspend fun registrarPedido(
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

            actualizarPedidos()
            actualizarResumen()
            pedido
        }
    }

    override suspend fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido = synchronized(bloqueo) {
        val actualizado = registro.actualizarEstadoPedido(
            pedidoId,
            nuevoEstado
        )

        actualizarPedidos()

        actualizado
    }

    private fun actualizarPedidos() {
        _pedidos.value = registro.listarPedidos()
    }

    private fun actualizarResumen() {
        _resumen.value = registro.resumen()
    }
}
