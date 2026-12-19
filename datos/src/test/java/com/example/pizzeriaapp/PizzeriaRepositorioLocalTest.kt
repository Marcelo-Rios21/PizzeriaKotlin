package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal
import com.example.pizzeriaapp.repository.ProductoRepositorio
import com.example.pizzeriaapp.repository.PedidoRepositorio
import com.example.pizzeriaapp.repository.RegistroRepositorio
import com.example.pizzeriaapp.repository.ResumenRepositorio
import java.time.LocalDate
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import com.example.pizzeriaapp.model.Pedido

class PizzeriaRepositorioLocalTest {

    private suspend fun <T : Throwable> verificarExcepcion(
        tipo: Class<T>,
        accion: suspend () -> Unit
    ): T {
        try {
            accion()
        } catch (error: Throwable) {
            if (tipo.isInstance(error)) {
                return tipo.cast(error)
            }

            throw AssertionError(
                "Tipo de excepcion inesperado.",
                error
            )
        }

        throw AssertionError(
            "No se produjo la excepcion esperada."
        )
    }

    private val fecha = LocalDate.of(2026, 11, 14)

    private fun cliente(nombre: String = "Ana") = Cliente(
        nombre,
        "Direccion de prueba",
        "56911111111",
        "$nombre@ejemplo.cl"
    )

    private fun producto(nombre: String = "Pepperoni") =
        Producto(
            nombre,
            12000.0,
            emptyMap()
        )

    // REP-14
    @Test
    fun actualizaPedidoDuranteCicloCompleto() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()
        val pedidos: PedidoRepositorio = local

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val inicial = pedidos.registrarPedido(
            1,
            listOf(1),
            fecha = fecha
        )

        val preparado = pedidos.actualizarEstadoPedido(
            inicial.id,
            EstadoPedido.EN_PREPARACION
        )

        local.registrarRepartidor(
            com.example.pizzeriaapp.model.Repartidor(
                "Luis", "12345678"
            )
        )

        local.asignarRepartidor(inicial.id, 1)

        val enCamino = pedidos.actualizarEstadoPedido(
            inicial.id,
            EstadoPedido.EN_CAMINO
        )

        val entregado = pedidos.actualizarEstadoPedido(
            inicial.id,
            EstadoPedido.ENTREGADO
        )

        assertEquals(
            EstadoPedido.PENDIENTE,
            inicial.estado
        )

        assertEquals(
            EstadoPedido.EN_PREPARACION,
            preparado.estado
        )

        assertEquals(
            EstadoPedido.EN_CAMINO,
            enCamino.estado
        )

        assertEquals(
            EstadoPedido.ENTREGADO,
            entregado.estado
        )

        assertEquals(inicial.id, entregado.id)

        assertEquals(
            inicial.calcularTotal(),
            entregado.calcularTotal(),
            0.001
        )

        assertEquals(1, local.resumen.value.totalPedidos)

        verificarExcepcion(
            IllegalStateException::class.java
        ) {
            pedidos.actualizarEstadoPedido(
                inicial.id,
                EstadoPedido.PENDIENTE
            )
        }
    }

    // REP-15
    @Test
    fun cancelaPedidoSinEliminarRegistro() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()
        val pedidos: PedidoRepositorio = local

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val inicial = pedidos.registrarPedido(
            1,
            listOf(1),
            fecha = fecha
        )

        val cancelado = pedidos.cancelarPedido(inicial.id)

        assertEquals(
            EstadoPedido.CANCELADO,
            cancelado.estado
        )

        assertEquals(inicial.id, cancelado.id)
        assertEquals(1, local.resumen.value.totalPedidos)

        verificarExcepcion(
            IllegalStateException::class.java
        ) {
            pedidos.actualizarEstadoPedido(
                inicial.id,
                EstadoPedido.EN_PREPARACION
            )
        }

        verificarExcepcion(
            IllegalStateException::class.java
        ) {
            pedidos.cancelarPedido(inicial.id)
        }

        val siguiente = pedidos.registrarPedido(
            1,
            listOf(1),
            fecha = fecha
        )

        assertEquals(2, siguiente.id)
        assertEquals(2, local.resumen.value.totalPedidos)
    }

    // REP-16
    @Test
    fun rechazaEstadoInvalidoYPedidoInexistente() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()
        val pedidos: PedidoRepositorio = local

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val inicial = pedidos.registrarPedido(
            1,
            listOf(1),
            fecha = fecha
        )

        val resumenAnterior = local.resumen.value

        verificarExcepcion(
            IllegalStateException::class.java
        ) {
            pedidos.actualizarEstadoPedido(
                inicial.id,
                EstadoPedido.ENTREGADO
            )
        }

        verificarExcepcion(
            IllegalArgumentException::class.java
        ) {
            pedidos.actualizarEstadoPedido(
                999,
                EstadoPedido.EN_PREPARACION
            )
        }

        assertEquals(
            resumenAnterior,
            local.resumen.value
        )

        val preparado = pedidos.actualizarEstadoPedido(
            inicial.id,
            EstadoPedido.EN_PREPARACION
        )

        assertEquals(
            EstadoPedido.EN_PREPARACION,
            preparado.estado
        )
    }

    // REP-17
    @Test
    fun consultaPedidosPorIdYProtegeInstantaneas() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()
        val pedidos: PedidoRepositorio = local

        assertEquals(
            emptyList<Pedido>(),
            pedidos.pedidosRegistrados.value
        )

        assertEquals(null, pedidos.obtenerPedido(1))

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val primero = pedidos.registrarPedido(
            1, listOf(1), fecha = fecha
        )

        val anterior = pedidos.pedidosRegistrados.value

        val segundo = pedidos.registrarPedido(
            1, listOf(1, 1), fecha = fecha
        )

        val actual = pedidos.pedidosRegistrados.value

        assertEquals(1, anterior.size)
        assertEquals(2, actual.size)
        assertSame(primero, pedidos.obtenerPedido(1))
        assertSame(segundo, pedidos.obtenerPedido(2))
        assertEquals(null, pedidos.obtenerPedido(999))

        verificarExcepcion(
            UnsupportedOperationException::class.java
        ) {
            (actual as MutableList<Pedido>).clear()
        }

        assertEquals(
            listOf(1, 2),
            pedidos.pedidosRegistrados.value.map { it.id }
        )

        assertEquals(2, local.resumen.value.totalPedidos)
    }

    // REP-18
    @Test
    fun publicaRegistroActualizacionYCancelacion() {
        runBlocking {
            withTimeout(10000L) {
                val local = PizzeriaRepositorioLocal()
                val pedidos: PedidoRepositorio = local

                local.registrarCliente(cliente())
                local.registrarProducto(producto())

                val registroPublicado = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {
                    pedidos.pedidosRegistrados.first {
                        it.size == 1
                    }
                }

                val inicial = pedidos.registrarPedido(
                    1, listOf(1), fecha = fecha
                )

                val instantaneaInicial =
                    registroPublicado.await()

                assertSame(
                    inicial,
                    instantaneaInicial.single()
                )

                val preparacionPublicada = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {
                    pedidos.pedidosRegistrados.first {
                        it.singleOrNull()?.estado ==
                            EstadoPedido.EN_PREPARACION
                    }
                }

                val preparado =
                    pedidos.actualizarEstadoPedido(
                        inicial.id,
                        EstadoPedido.EN_PREPARACION
                    )

                val instantaneaPreparada =
                    preparacionPublicada.await()

                assertSame(
                    preparado,
                    instantaneaPreparada.single()
                )

                val cancelacionPublicada = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {
                    pedidos.pedidosRegistrados.first {
                        it.singleOrNull()?.estado ==
                            EstadoPedido.CANCELADO
                    }
                }

                val cancelado =
                    pedidos.cancelarPedido(inicial.id)

                assertSame(
                    cancelado,
                    cancelacionPublicada.await().single()
                )

                assertSame(
                    cancelado,
                    pedidos.obtenerPedido(inicial.id)
                )

                assertEquals(
                    EstadoPedido.PENDIENTE,
                    instantaneaInicial.single().estado
                )

                assertEquals(
                    EstadoPedido.EN_PREPARACION,
                    instantaneaPreparada.single().estado
                )

                assertEquals(
                    1,
                    pedidos.pedidosRegistrados.value.size
                )

                assertEquals(
                    1,
                    local.resumen.value.totalPedidos
                )
            }
        }
    }

    // REP-19
    @Test
    fun conservaInstantaneaAnteOperacionesInvalidas() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()
        val pedidos: PedidoRepositorio = local

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val inicial = pedidos.registrarPedido(
            1, listOf(1), fecha = fecha
        )

        val anterior = pedidos.pedidosRegistrados.value

        verificarExcepcion(
            IllegalArgumentException::class.java
        ) {
            pedidos.registrarPedido(
                1, listOf(999), fecha = fecha
            )
        }

        assertSame(
            anterior,
            pedidos.pedidosRegistrados.value
        )

        verificarExcepcion(
            IllegalStateException::class.java
        ) {
            pedidos.actualizarEstadoPedido(
                inicial.id,
                EstadoPedido.ENTREGADO
            )
        }

        assertSame(
            anterior,
            pedidos.pedidosRegistrados.value
        )

        verificarExcepcion(
            IllegalArgumentException::class.java
        ) {
            pedidos.cancelarPedido(999)
        }

        assertSame(
            anterior,
            pedidos.pedidosRegistrados.value
        )

        assertSame(
            inicial,
            pedidos.obtenerPedido(inicial.id)
        )

        assertEquals(
            EstadoPedido.PENDIENTE,
            inicial.estado
        )
    }

    // REP-20
    @Test
    fun controlaActualizacionesConcurrentesDelMismoPedido() {
        runBlocking {
            withTimeout(10000L) {
                val local = PizzeriaRepositorioLocal()
                val pedidos: PedidoRepositorio = local

                local.registrarCliente(cliente())
                local.registrarProducto(producto())

                val inicial = pedidos.registrarPedido(
                    1, listOf(1), fecha = fecha
                )

                val resultados = List(2) {
                    async(Dispatchers.Default) {
                        runCatching {
                            pedidos.actualizarEstadoPedido(
                                inicial.id,
                                EstadoPedido.EN_PREPARACION
                            )
                        }
                    }
                }.awaitAll()

                assertEquals(
                    1,
                    resultados.count { it.isSuccess }
                )

                assertEquals(
                    1,
                    resultados.count {
                        it.exceptionOrNull() is
                            IllegalStateException
                    }
                )

                val actualizado =
                    resultados.single {
                        it.isSuccess
                    }.getOrThrow()

                assertSame(
                    actualizado,
                    pedidos.obtenerPedido(inicial.id)
                )

                assertEquals(
                    EstadoPedido.EN_PREPARACION,
                    actualizado.estado
                )

                assertEquals(
                    EstadoPedido.PENDIENTE,
                    inicial.estado
                )

                assertEquals(
                    1,
                    pedidos.pedidosRegistrados.value.size
                )

                assertEquals(
                    1,
                    local.resumen.value.totalPedidos
                )
            }
        }
    }

    // REP-01
    @Test
    fun iniciaConResumenVacio() = runBlocking<Unit> {
        val repositorio: ResumenRepositorio =
            PizzeriaRepositorioLocal()

        assertEquals(
            ResumenPizzeria(0, 0, null),
            repositorio.resumen.value
        )
    }

    // REP-02
    @Test
    fun comparteDatosEntreLosCuatroContratos() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()

        val resumen: ResumenRepositorio = local
        val registro: RegistroRepositorio = local
        val productos: ProductoRepositorio = local

        val ultimoCliente = cliente("Luis")
        val ultimoProducto = producto("Margarita")

        registro.registrarCliente(cliente())
        registro.registrarCliente(ultimoCliente)

        productos.registrarProducto(producto())
        productos.registrarProducto(ultimoProducto)

        assertEquals(
            ResumenPizzeria(2, 0, "Luis"),
            resumen.resumen.value
        )

        val pedidos: PedidoRepositorio = local

        val pedido = pedidos.registrarPedido(
            clienteId = 2,
            productoIds = listOf(2),
            fecha = fecha
        )

        assertEquals(ultimoCliente.conId(2), pedido.cliente)
        assertEquals(ultimoProducto.conId(2), pedido.productos.single())

        assertSame(
            registro.clientesRegistrados.value.last(),
            pedido.cliente
        )

        assertSame(
            productos.productosRegistrados.value.last(),
            pedido.productos.single()
        )

        assertEquals(2, pedido.cliente.id)
        assertEquals(2, pedido.productos.single().id)
        assertEquals(fecha, pedido.fecha)
        assertEquals(1, pedido.id)
        assertEquals(14280.0, pedido.calcularTotal(), 0.001)

        assertEquals(
            ResumenPizzeria(2, 1, "Luis"),
            resumen.resumen.value
        )
    }

    // REP-03
    @Test
    fun registrarProductoNoAlteraElResumen() = runBlocking<Unit> {
        val repositorio = PizzeriaRepositorioLocal()

        repositorio.registrarCliente(cliente())

        val anterior = repositorio.resumen.value

        repositorio.registrarProducto(producto())

        assertEquals(
            anterior,
            repositorio.resumen.value
        )
    }

    // REP-04
    @Test
    fun rechazaPedidoSinClienteSinModificarRegistros() = runBlocking<Unit> {
        val repositorio = PizzeriaRepositorioLocal()

        repositorio.registrarProducto(producto())

        val anterior = repositorio.resumen.value

        val error = verificarExcepcion(
            IllegalArgumentException::class.java
        ) {
            repositorio.registrarPedido(1, listOf(1), fecha = fecha)
        }

        assertEquals(
            "El cliente seleccionado no existe.",
            error.message
        )

        assertEquals(
            anterior,
            repositorio.resumen.value
        )

        repositorio.registrarCliente(cliente())

        val pedido = repositorio.registrarPedido(1, listOf(1), fecha = fecha)

        assertEquals(1, pedido.id)
        assertEquals(1, repositorio.resumen.value.totalPedidos)
    }

    // REP-05
    @Test
    fun rechazaPedidoSinProductoSinModificarRegistros() = runBlocking<Unit> {
        val repositorio = PizzeriaRepositorioLocal()

        repositorio.registrarCliente(cliente())

        val anterior = repositorio.resumen.value

        val error = verificarExcepcion(
            IllegalArgumentException::class.java
        ) {
            repositorio.registrarPedido(1, listOf(1), fecha = fecha)
        }

        assertEquals(
            "El producto seleccionado no existe: 1.",
            error.message
        )

        assertEquals(
            anterior,
            repositorio.resumen.value
        )

        repositorio.registrarProducto(producto())

        val pedido = repositorio.registrarPedido(1, listOf(1), fecha = fecha)

        assertEquals(1, pedido.id)
        assertEquals(1, repositorio.resumen.value.totalPedidos)
    }

    // REP-06
    @Test
    fun publicaCambiosAObservadoresDelResumen() {
        runBlocking {
            withTimeout(10000L) {
                val local = PizzeriaRepositorioLocal()

                val resumen: ResumenRepositorio = local
                val registro: RegistroRepositorio = local
                val productos: ProductoRepositorio = local

                val cambioCliente = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {
                    resumen.resumen.first {
                        it.totalClientes == 1
                    }
                }

                registro.registrarCliente(cliente())

                assertEquals(
                    ResumenPizzeria(1, 0, "Ana"),
                    cambioCliente.await()
                )

                productos.registrarProducto(producto())

                val cambioPedido = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {
                    resumen.resumen.first {
                        it.totalPedidos == 1
                    }
                }

                local.registrarPedido(1, listOf(1), fecha = fecha)

                assertEquals(
                    ResumenPizzeria(1, 1, "Ana"),
                    cambioPedido.await()
                )
            }
        }
    }

    // REP-07
    @Test
    fun conservaRegistrosDuranteOperacionesConcurrentes() {
        runBlocking {
            withTimeout(10000L) {
                val repositorio = PizzeriaRepositorioLocal()

                repositorio.registrarProducto(producto())

                val cantidad = 20

                List(cantidad) { indice ->
                    async(Dispatchers.Default) {
                        repositorio.registrarCliente(
                            cliente("Cliente $indice")
                        )
                    }
                }.awaitAll()

                assertEquals(
                    cantidad,
                    repositorio.resumen.value.totalClientes
                )

                val pedidos = List(cantidad) { indice ->
                    async(Dispatchers.Default) {
                        repositorio.registrarPedido(
                            clienteId = indice + 1,
                            productoIds = listOf(1),
                            fecha = fecha
                        )
                    }
                }.awaitAll()

                assertEquals(
                    (1..cantidad).toSet(),
                    pedidos.map { it.cliente.id }.toSet()
                )

                assertEquals(
                    cantidad,
                    repositorio.resumen.value.totalPedidos
                )

                assertEquals(
                    (1..cantidad).toSet(),
                    pedidos.map { it.id }.toSet()
                )
            }
        }
    }

    // REP-10
    @Test
    fun registraPedidoConClienteYProductosSeleccionados() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()
        val pedidos: PedidoRepositorio = local

        local.registrarCliente(cliente("Ana"))
        local.registrarCliente(cliente("Luis"))

        local.registrarProducto(producto("Pepperoni"))

        local.registrarProducto(
            Producto("Margarita", 10000.0, emptyMap())
        )

        local.registrarProducto(
            Producto("Pepperoni", 15000.0, emptyMap())
        )

        val pedido = pedidos.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1, 1, 2),
            notas = "  Sin cebolla  ",
            fecha = fecha
        )

        assertEquals(1, pedido.id)
        assertEquals(1, pedido.cliente.id)
        assertEquals("Ana", pedido.cliente.nombre)

        assertEquals(
            listOf(1, 1, 2),
            pedido.productos.map { it.id }
        )

        assertEquals("Sin cebolla", pedido.notas)
        assertEquals(fecha, pedido.fecha)
        assertEquals(34000.0, pedido.subtotal, 0.001)
        assertEquals(40460.0, pedido.calcularTotal(), 0.001)

        assertEquals(
            ResumenPizzeria(2, 1, "Luis"),
            local.resumen.value
        )
    }

    // REP-11
    @Test
    fun rechazaPedidoConClienteInexistente() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val anterior = local.resumen.value

        verificarExcepcion(IllegalArgumentException::class.java) {
            local.registrarPedido(
                clienteId = 999,
                productoIds = listOf(1),
                fecha = fecha
            )
        }

        assertEquals(anterior, local.resumen.value)
    }

    // REP-12
    @Test
    fun rechazaPedidoSinProductosSeleccionados() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val anterior = local.resumen.value

        verificarExcepcion(IllegalArgumentException::class.java) {
            local.registrarPedido(
                clienteId = 1,
                productoIds = emptyList(),
                fecha = fecha
            )
        }

        assertEquals(anterior, local.resumen.value)
    }

    // REP-13
    @Test
    fun rechazaProductosInexistentesSinCrearPedidoParcial() = runBlocking<Unit> {
        val local = PizzeriaRepositorioLocal()

        local.registrarCliente(cliente())
        local.registrarProducto(producto())

        val anterior = local.resumen.value

        verificarExcepcion(IllegalArgumentException::class.java) {
            local.registrarPedido(
                clienteId = 1,
                productoIds = listOf(1, 999),
                fecha = fecha
            )
        }

        assertEquals(anterior, local.resumen.value)

        val pedido = local.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1),
            notas = "   ",
            fecha = fecha
        )

        assertEquals(1, pedido.id)
        assertEquals(1, local.resumen.value.totalPedidos)
        assertEquals(1, pedido.productos.size)
        assertEquals(null, pedido.notas)
    }

    // REP-09
    @Test
    fun publicaCatalogosConIdentificadoresEstables() = runBlocking<Unit> {
        val repositorio = PizzeriaRepositorioLocal()

        assertEquals(
            emptyList<Cliente>(),
            repositorio.clientesRegistrados.value
        )

        assertEquals(
            emptyList<Producto>(),
            repositorio.productosRegistrados.value
        )

        repositorio.registrarCliente(cliente("Ana"))
        repositorio.registrarProducto(producto("Pepperoni"))

        val clientesIniciales =
            repositorio.clientesRegistrados.value

        val productosIniciales =
            repositorio.productosRegistrados.value

        repositorio.registrarCliente(cliente("Ana"))

        repositorio.registrarProducto(
            Producto(
                nombre = "Pepperoni",
                precio = 15000.0,
                ingredientes = emptyMap()
            )
        )

        val clientes = repositorio.clientesRegistrados.value
        val productos = repositorio.productosRegistrados.value

        assertEquals(listOf(1, 2), clientes.map { it.id })
        assertEquals(listOf(1, 2), productos.map { it.id })

        assertEquals(
            listOf(12000.0, 15000.0),
            productos.map { it.precio }
        )

        assertEquals(1, clientesIniciales.size)
        assertEquals(1, productosIniciales.size)

        assertEquals(1, clientesIniciales.single().id)
        assertEquals(1, productosIniciales.single().id)
    }

    // REP-08
    @Test
    fun mantieneInstanciasDeRepositorioIndependientes() = runBlocking<Unit> {
        val primero = PizzeriaRepositorioLocal()
        val segundo = PizzeriaRepositorioLocal()

        primero.registrarCliente(cliente())
        primero.registrarProducto(producto())
        primero.registrarPedido(1, listOf(1), fecha = fecha)

        assertEquals(
            ResumenPizzeria(1, 1, "Ana"),
            primero.resumen.value
        )

        assertEquals(
            ResumenPizzeria(0, 0, null),
            segundo.resumen.value
        )

        segundo.registrarCliente(cliente("Luis"))

        assertEquals(
            ResumenPizzeria(1, 0, "Luis"),
            segundo.resumen.value
        )

        assertEquals(
            ResumenPizzeria(1, 1, "Ana"),
            primero.resumen.value
        )
    }
}
