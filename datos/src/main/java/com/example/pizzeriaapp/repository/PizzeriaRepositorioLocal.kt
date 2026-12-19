package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.local.RegistroPizzeria
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import java.time.LocalDate
import com.example.pizzeriaapp.model.SesionUsuario
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.model.PedidoPortal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.example.pizzeriaapp.model.PromocionPortal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PizzeriaRepositorioLocal : PizzeriaRepositorio {

    override val estadoDatos =
        MutableStateFlow(EstadoDatos.DISPONIBLE).asStateFlow()

    private val registro = RegistroPizzeria()
    private val bloqueo = Any()
    private var ultimoRepartidorId = 0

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
                    _repartidores.value + repartidor.conId(++ultimoRepartidorId)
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
        fecha: LocalDate,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido {
        return synchronized(bloqueo) {
            val pedido = registro.registrarPedido(
                clienteId = clienteId,
                productoIds = productoIds,
                notas = notas,
                fecha = fecha,
                preferenciasEntrega = preferenciasEntrega,
                entregaEstimadaMillis = entregaEstimadaMillis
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

    private val _archivados = MutableStateFlow<List<Pedido>>(emptyList())

    override val pedidosArchivados = _archivados.asStateFlow()

    private fun actualizarPedidos() {
        _archivados.value = registro.listarArchivados()
        _pedidos.value = registro.listarPedidos()
    }

    private fun actualizarResumen() {
        _resumen.value = registro.resumen()
    }

    override suspend fun actualizarCliente(cliente: Cliente) {
        synchronized(bloqueo) {
            registro.actualizarCliente(cliente)
            _clientes.value = registro.listarClientes()
            actualizarResumen()
        }
    }

    override suspend fun eliminarCliente(id: Int) {
        synchronized(bloqueo) {
            registro.eliminarCliente(id)
            _clientes.value = registro.listarClientes()
            actualizarResumen()
        }
    }

    override suspend fun actualizarProducto(producto: Producto) {
        synchronized(bloqueo) {
            registro.actualizarProducto(producto)
            _productos.value = registro.listarProductos()
        }
    }

    override suspend fun eliminarProducto(id: Int) {
        synchronized(bloqueo) {
            registro.eliminarProducto(id)
            _productos.value = registro.listarProductos()
        }
    }

    override suspend fun actualizarRepartidor(
        repartidor: com.example.pizzeriaapp.model.Repartidor
    ) {
        synchronized(bloqueo) {
            require(repartidor.nombre.isNotBlank() &&
                repartidor.contacto.isNotBlank()) {
                "Completa los datos del repartidor."
            }

            require(_repartidores.value.any {
                it.posicion == repartidor.posicion
            }) {
                "El repartidor no existe."
            }

            _repartidores.value =
                java.util.Collections.unmodifiableList(
                    _repartidores.value.map {
                        if (it.posicion == repartidor.posicion)
                            repartidor else it
                    }
                )
        }
    }

    override suspend fun eliminarRepartidor(id: Int) {
        synchronized(bloqueo) {
            require(_repartidores.value.any { it.posicion == id }) {
                "El repartidor no existe."
            }

            _repartidores.value =
                java.util.Collections.unmodifiableList(
                    _repartidores.value.filterNot { it.posicion == id }
                )
        }
    }

    override suspend fun editarPedido(
        pedidoId: Int,
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido = synchronized(bloqueo) {
        registro.editarPedido(
            pedidoId, clienteId, productoIds, notas,
            preferenciasEntrega, entregaEstimadaMillis
        ).also {
            actualizarPedidos()
        }
    }

    override suspend fun asignarRepartidor(
        pedidoId: Int,
        repartidorId: Int
    ): Pedido = synchronized(bloqueo) {
        val repartidor = _repartidores.value.firstOrNull {
            it.posicion == repartidorId
        } ?: throw IllegalArgumentException("El repartidor no existe.")

        registro.modificarPedido(pedidoId) {
            it.asignarRepartidor(repartidor)
        }.also {
            actualizarPedidos()
        }
    }

    override suspend fun eliminarPedido(
        pedidoId: Int
    ): Pedido = synchronized(bloqueo) {
        registro.modificarPedido(pedidoId) {
            it.eliminar()
        }.also {
            actualizarPedidos()
            actualizarResumen()
        }
    }

    override fun observarPortal(
        usuario: SesionUsuario
    ): Flow<EstadoPortal> {
        if (usuario.rol != RolUsuario.CLIENTE) {
            return flowOf(EstadoPortal.SinAcceso)
        }

        val clienteId = usuario.clienteId

        if (clienteId == null || clienteId <= 0) {
            return flowOf(EstadoPortal.SinVinculo)
        }

        return combine(
            pedidosRegistrados,
            pedidosArchivados
        ) { activos, archivados ->

            val pedidos = (activos + archivados)
                .filter { it.cliente.id == clienteId }
                .map { PedidoPortal.desde(it) }
                .sortedByDescending { it.id }

            EstadoPortal.Disponible(
                uid = usuario.uid,
                clienteId = clienteId,
                pedidos = pedidos
            )
        }
    }

    override suspend fun sincronizarPortal(): Int = 0

    private val _promociones =
        MutableStateFlow<List<PromocionPortal>>(emptyList())

    override fun observarPromociones(
        usuario: SesionUsuario
    ): Flow<EstadoPromociones> {
        if (
            usuario.rol != RolUsuario.PERSONAL &&
            (usuario.clienteId ?: 0) <= 0
        ) {
            return flowOf(EstadoPromociones.SinAcceso)
        }

        return _promociones.map { lista ->
            EstadoPromociones.Disponible(
                usuario.uid,
                if (usuario.rol == RolUsuario.PERSONAL)
                    lista else lista.filter { it.activa }
            )
        }
    }

    override suspend fun publicarPromocion(
        titulo: String,
        mensaje: String,
        dias: Int
    ) {
        synchronized(bloqueo) {
            val promocion = PromocionPortal.crear(
                java.util.UUID.randomUUID().toString(),
                titulo, mensaje, dias
            )

            _promociones.value = _promociones.value + promocion
        }
    }

    override suspend fun desactivarPromocion(id: String) {
        synchronized(bloqueo) {
            require(_promociones.value.any { it.id == id })

            _promociones.value = _promociones.value.map {
                if (it.id == id) it.copy(activa = false)
                else it
            }
        }
    }
}
