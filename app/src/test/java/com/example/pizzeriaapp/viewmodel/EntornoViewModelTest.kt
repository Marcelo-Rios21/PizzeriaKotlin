package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import com.example.pizzeriaapp.repository.ProductoRepositorio
import com.example.pizzeriaapp.repository.PedidoRepositorio
import com.example.pizzeriaapp.repository.RegistroRepositorio
import com.example.pizzeriaapp.repository.ResumenRepositorio
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.util.Collections
import kotlinx.coroutines.flow.asStateFlow

@OptIn(ExperimentalCoroutinesApi::class)
abstract class EntornoViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    protected val dispatcher = StandardTestDispatcher()

    private val viewModels = mutableListOf<ViewModel>()

    @Before
    fun prepararEntorno() {
        Dispatchers.setMain(dispatcher)
    }

    protected fun <T : ViewModel> controlar(
        viewModel: T
    ): T {
        viewModels.add(viewModel)
        return viewModel
    }

    @After
    fun liberarEntorno() {
        try {
            viewModels.forEach {
                it.viewModelScope.cancel()
            }

            dispatcher.scheduler.runCurrent()
        } finally {
            viewModels.clear()
            Dispatchers.resetMain()
        }
    }
}

internal class RepositorioPruebas :
    ResumenRepositorio,
    RegistroRepositorio,
    ProductoRepositorio,
    PedidoRepositorio {

    private val estadoResumen = MutableStateFlow(
        ResumenPizzeria(0, 0, null)
    )

    override val resumen: StateFlow<ResumenPizzeria> =
        estadoResumen

    val clientes = mutableListOf<Cliente>()
    private var ultimoClienteId = 0
    private var ultimoProductoId = 0

    val productos = mutableListOf<Producto>()

    private val estadoClientes =
        MutableStateFlow<List<Cliente>>(emptyList())

    override val clientesRegistrados: StateFlow<List<Cliente>> =
        estadoClientes

    private val estadoProductos =
        MutableStateFlow<List<Producto>>(emptyList())

    override val productosRegistrados: StateFlow<List<Producto>> =
        estadoProductos

    var solicitudesPedido = 0
        private set

    val pedidos = mutableListOf<Pedido>()

    private val _pedidos = MutableStateFlow<List<Pedido>>(
        emptyList()
    )

    override val pedidosRegistrados: StateFlow<List<Pedido>> =
        _pedidos.asStateFlow()

    private val _archivados = MutableStateFlow<List<Pedido>>(emptyList())

    override val pedidosArchivados = _archivados.asStateFlow()

    val repartidoresPrueba =
        mutableListOf<com.example.pizzeriaapp.model.Repartidor>()

    private fun actualizarPedidos() {
        _archivados.value = pedidos.filter { it.eliminado }
        _pedidos.value =
            Collections.unmodifiableList(pedidos.filterNot { it.eliminado })
    }

    var errorPedido: Exception? = null

    fun publicarResumen(valor: ResumenPizzeria) {
        estadoResumen.value = valor
    }

    override suspend fun registrarCliente(cliente: Cliente) {
        clientes.add(
            Cliente(
                nombre = cliente.nombre,
                direccion = cliente.direccion,
                telefono = cliente.telefono,
                correo = cliente.correo,
                id = ++ultimoClienteId,
                preferenciasCompra = cliente.preferenciasCompra
            )
        )
        estadoClientes.value = clientes.toList()
    }

    override suspend fun registrarProducto(producto: Producto) {
        productos.add(
            Producto(
                nombre = producto.nombre,
                precio = producto.precio,
                ingredientes = producto.ingredientes.toMap(),
                categoria = producto.categoria,
                id = ++ultimoProductoId,
                tamano = producto.tamano
            )
        )
        estadoProductos.value = productos.toList()
    }

    override suspend fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido {
        val indice = pedidos.indexOfFirst {
            it.id == pedidoId
        }

        require(indice >= 0) {
            "El pedido seleccionado no existe: $pedidoId."
        }

        val actualizado =
            pedidos[indice].cambiarEstado(nuevoEstado)

        pedidos[indice] = actualizado
        actualizarPedidos()

        return actualizado
    }

    override suspend fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        fecha: LocalDate,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido {
        solicitudesPedido++

        errorPedido?.let { throw it }

        val pedido = Pedido(
            id = solicitudesPedido,
            cliente = clientes.first { it.id == clienteId },
            productos = productoIds.map { id ->
                productos.first { it.id == id }
            },
            notas = notas,
            fecha = fecha,
            preferenciasEntrega = preferenciasEntrega,
            entregaEstimadaMillis = entregaEstimadaMillis
        )

        pedidos.add(pedido)
        actualizarPedidos()

        return pedido
    }

    override suspend fun actualizarCliente(cliente: Cliente) {
        val indice = clientes.indexOfFirst { it.id == cliente.id }
        require(indice >= 0)
        clientes[indice] = cliente
        estadoClientes.value = clientes.toList()
    }

    override suspend fun eliminarCliente(id: Int) {
        require(clientes.removeAll { it.id == id })
        estadoClientes.value = clientes.toList()
    }

    override suspend fun actualizarProducto(producto: Producto) {
        val indice = productos.indexOfFirst { it.id == producto.id }
        require(indice >= 0)
        productos[indice] = producto
        estadoProductos.value = productos.toList()
    }

    override suspend fun eliminarProducto(id: Int) {
        require(productos.removeAll { it.id == id })
        estadoProductos.value = productos.toList()
    }

    private fun modificarPedido(
        pedidoId: Int,
        operacion: (Pedido) -> Pedido
    ): Pedido {
        val indice = pedidos.indexOfFirst { it.id == pedidoId }
        require(indice >= 0)

        val actualizado = operacion(pedidos[indice])
        pedidos[indice] = actualizado
        actualizarPedidos()
        return actualizado
    }

    override suspend fun editarPedido(
        pedidoId: Int,
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido = modificarPedido(pedidoId) {
        it.editar(
            clientes.first { cliente -> cliente.id == clienteId },
            productoIds.map { id ->
                productos.first { producto -> producto.id == id }
            },
            notas, preferenciasEntrega, entregaEstimadaMillis
        )
    }

    override suspend fun asignarRepartidor(
        pedidoId: Int,
        repartidorId: Int
    ): Pedido = modificarPedido(pedidoId) {
        it.asignarRepartidor(
            repartidoresPrueba.first { rep ->
                rep.posicion == repartidorId
            }
        )
    }

    override suspend fun eliminarPedido(
        pedidoId: Int
    ): Pedido = modificarPedido(pedidoId) {
        it.eliminar()
    }
}
