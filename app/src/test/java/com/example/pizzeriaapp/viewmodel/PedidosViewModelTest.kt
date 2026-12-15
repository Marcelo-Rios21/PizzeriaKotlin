package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.EstadoPedido
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModelTest : EntornoViewModelTest() {

    private fun crearViewModel(
        repositorio: RepositorioPruebas,
        estadoGuardado: SavedStateHandle =
            SavedStateHandle()
    ): PedidosViewModel = controlar(
        PedidosViewModel(
            repositorio,
            repositorio,
            repositorio,
            estadoGuardado
        )
    )

    private fun prepararCatalogos(
        repositorio: RepositorioPruebas
    ) {
        if (repositorio.clientes.isEmpty()) {
            repositorio.registrarCliente(
                Cliente(
                    "Ana",
                    "Direccion de prueba",
                    "123456",
                    "ana@ejemplo.cl"
                )
            )
        }

        if (repositorio.productos.isEmpty()) {
            repositorio.registrarProducto(
                Producto("Pepperoni", 12000.0, emptyMap())
            )
        }
    }

    private fun seleccionarPedido(
        viewModel: PedidosViewModel,
        repositorio: RepositorioPruebas
    ) {
        prepararCatalogos(repositorio)

        viewModel.seleccionarCliente(1)
        viewModel.agregarProducto(1)
    }

    @Test
    fun registraPedidoConSeleccionExplicitaYNotas() =
        runTest {
            val repositorio = RepositorioPruebas()

            prepararCatalogos(repositorio)

            repositorio.registrarCliente(
                Cliente(
                    "Luis",
                    "Otra direccion",
                    "987654",
                    "luis@ejemplo.cl"
                )
            )

            repositorio.registrarProducto(
                Producto("Margarita", 10000.0, emptyMap())
            )

            val viewModel = crearViewModel(repositorio)

            viewModel.seleccionarCliente(1)
            viewModel.agregarProducto(1)
            viewModel.agregarProducto(2)
            viewModel.agregarProducto(2)
            viewModel.cambiarNotas("Sin cebolla")

            viewModel.registrarPedido()



            val pedido = repositorio.pedidos.single()

            assertEquals(1, pedido.cliente.id)
            assertEquals(
                listOf(1, 2, 2),
                pedido.productos.map { it.id }
            )
            assertEquals("Sin cebolla", pedido.notas)

            assertEquals(
                EstadoSeleccionPedido(),
                viewModel.seleccionPedido.value
            )
        }

    @Test
    fun rechazaPedidoSinSeleccionExplicita() {
        val repositorio = RepositorioPruebas()
        prepararCatalogos(repositorio)

        val viewModel = crearViewModel(repositorio)

        viewModel.registrarPedido()

        assertEquals(
            "Selecciona un cliente.",
            viewModel.mensajePedido.value
        )

        viewModel.seleccionarCliente(1)
        viewModel.registrarPedido()

        assertEquals(
            "Selecciona al menos un producto.",
            viewModel.mensajePedido.value
        )

        assertEquals(0, repositorio.solicitudesPedido)
        assertTrue(repositorio.pedidos.isEmpty())
    }

    @Test
    fun recuperaSeleccionPedidoDesdeEstadoGuardado() {
        val repositorio = RepositorioPruebas()
        prepararCatalogos(repositorio)

        val guardado = SavedStateHandle()

        val primero = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        primero.seleccionarCliente(1)
        primero.agregarProducto(1)
        primero.agregarProducto(1)
        primero.quitarProducto(1)
        primero.cambiarNotas("Sin cebolla")

        val segundo = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        assertEquals(
            EstadoSeleccionPedido(
                clienteId = 1,
                productoIds = listOf(1),
                notas = "Sin cebolla"
            ),
            segundo.seleccionPedido.value
        )
    }

    @Test
    fun registraPedidoInmediatamenteYEvitaDuplicados() {
        val repositorio = RepositorioPruebas()
        val vm = crearViewModel(repositorio)

        seleccionarPedido(vm, repositorio)
        vm.registrarPedido()

        assertEquals("Pedido registrado.", vm.mensajePedido.value)
        assertEquals(1, vm.pedidosRegistrados.value.size)

        vm.registrarPedido()

        assertEquals(1, repositorio.solicitudesPedido)
        assertEquals(1, vm.pedidosRegistrados.value.size)
    }

    @Test
    fun informaErrorDeNegocioYConservaSeleccion() {
        val repositorio = RepositorioPruebas()
        val vm = crearViewModel(repositorio)

        seleccionarPedido(vm, repositorio)
        val seleccion = vm.seleccionPedido.value

        repositorio.errorPedido =
            IllegalStateException("Error de negocio.")

        vm.registrarPedido()

        assertEquals("Error de negocio.", vm.mensajePedido.value)
        assertEquals(seleccion, vm.seleccionPedido.value)
        assertTrue(vm.pedidosRegistrados.value.isEmpty())
    }

    @Test
    fun limpiaMensajeSinEliminarPedido() {
        val repositorio = RepositorioPruebas()
        val vm = crearViewModel(repositorio)

        seleccionarPedido(vm, repositorio)
        vm.registrarPedido()
        vm.limpiarMensajePedido()

        assertNull(vm.mensajePedido.value)
        assertEquals(1, vm.pedidosRegistrados.value.size)
    }

    @Test
    fun controlaErrorInesperadoYPermiteReintentar() {
        val repositorio = RepositorioPruebas()
        val vm = crearViewModel(repositorio)

        seleccionarPedido(vm, repositorio)

        repositorio.errorPedido = RuntimeException("Error simulado")
        vm.registrarPedido()

        assertEquals(
            "No se pudo completar la operacion.",
            vm.mensajePedido.value
        )

        repositorio.errorPedido = null
        vm.registrarPedido()

        assertEquals("Pedido registrado.", vm.mensajePedido.value)
        assertEquals(1, vm.pedidosRegistrados.value.size)
    }

    @Test
    fun actualizaEstadoYConservaPedidosCancelados() {
        val repositorio = RepositorioPruebas()
        val vm = crearViewModel(repositorio)

        seleccionarPedido(vm, repositorio)
        vm.registrarPedido()

        vm.actualizarEstado(1, EstadoPedido.EN_PREPARACION)

        assertEquals(
            EstadoPedido.EN_PREPARACION,
            vm.pedidosRegistrados.value.single().estado
        )

        vm.cancelarPedido(1)

        assertEquals(
            EstadoPedido.CANCELADO,
            vm.pedidosRegistrados.value.single().estado
        )

        vm.actualizarEstado(1, EstadoPedido.ENTREGADO)

        assertEquals(
            EstadoPedido.CANCELADO,
            vm.pedidosRegistrados.value.single().estado
        )
    }

    @Test
    fun rechazaIdentificadoresInexistentes() {
        val repositorio = RepositorioPruebas()
        prepararCatalogos(repositorio)

        val vm = crearViewModel(repositorio)

        vm.seleccionarCliente(999)
        vm.agregarProducto(1)
        vm.registrarPedido()

        assertEquals(0, repositorio.solicitudesPedido)

        vm.seleccionarCliente(1)
        vm.agregarProducto(999)
        vm.registrarPedido()

        assertEquals(0, repositorio.solicitudesPedido)
    }
}
