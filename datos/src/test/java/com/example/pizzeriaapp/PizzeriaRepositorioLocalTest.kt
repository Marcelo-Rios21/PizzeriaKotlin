package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal
import com.example.pizzeriaapp.repository.ProductoRepositorio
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

class PizzeriaRepositorioLocalTest {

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

    // REP-01
    @Test
    fun iniciaConResumenVacio() {
        val repositorio: ResumenRepositorio =
            PizzeriaRepositorioLocal()

        assertEquals(
            ResumenPizzeria(0, 0, null),
            repositorio.resumen.value
        )
    }

    // REP-02
    @Test
    fun comparteDatosEntreLosTresContratos() {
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

        val pedido = registro.registrarPedido(fecha)

        assertSame(ultimoCliente, pedido.cliente)
        assertSame(ultimoProducto, pedido.productos.single())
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
    fun registrarProductoNoAlteraElResumen() {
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
    fun rechazaPedidoSinClienteSinModificarRegistros() {
        val repositorio = PizzeriaRepositorioLocal()

        repositorio.registrarProducto(producto())

        val anterior = repositorio.resumen.value

        val error = assertThrows(
            IllegalStateException::class.java
        ) {
            repositorio.registrarPedido(fecha)
        }

        assertEquals(
            "Primero registra un cliente.",
            error.message
        )

        assertEquals(
            anterior,
            repositorio.resumen.value
        )

        repositorio.registrarCliente(cliente())

        val pedido = repositorio.registrarPedido(fecha)

        assertEquals(1, pedido.id)
        assertEquals(1, repositorio.resumen.value.totalPedidos)
    }

    // REP-05
    @Test
    fun rechazaPedidoSinProductoSinModificarRegistros() {
        val repositorio = PizzeriaRepositorioLocal()

        repositorio.registrarCliente(cliente())

        val anterior = repositorio.resumen.value

        val error = assertThrows(
            IllegalStateException::class.java
        ) {
            repositorio.registrarPedido(fecha)
        }

        assertEquals(
            "Primero registra un producto.",
            error.message
        )

        assertEquals(
            anterior,
            repositorio.resumen.value
        )

        repositorio.registrarProducto(producto())

        val pedido = repositorio.registrarPedido(fecha)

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

                registro.registrarPedido(fecha)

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

                val pedidos = List(cantidad) {
                    async(Dispatchers.Default) {
                        repositorio.registrarPedido(fecha)
                    }
                }.awaitAll()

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

    // REP-08
    @Test
    fun mantieneInstanciasDeRepositorioIndependientes() {
        val primero = PizzeriaRepositorioLocal()
        val segundo = PizzeriaRepositorioLocal()

        primero.registrarCliente(cliente())
        primero.registrarProducto(producto())
        primero.registrarPedido(fecha)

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
