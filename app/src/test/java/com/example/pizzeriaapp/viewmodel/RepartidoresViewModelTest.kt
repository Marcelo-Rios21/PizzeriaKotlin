package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.test.runTest

class RepartidoresViewModelTest : EntornoViewModelTest() {

    @Test
    fun registraYConsultaRepartidores() = runTest {
        val repo = PizzeriaRepositorioLocal()
        val vm = RepartidoresViewModel(
            repo, repo, SavedStateHandle()
        )

        vm.cambiarNombre("Luis Soto")
        vm.cambiarContacto("12345678")
        vm.registrarRepartidor()
        dispatcher.scheduler.runCurrent()

        assertEquals(
            "Luis Soto",
            vm.repartidoresRegistrados.value.single().nombre
        )

        assertEquals("", vm.estado.value?.nombre)
    }

    @Test
    fun rechazaRepartidorIncompleto() = runTest {
        val repo = PizzeriaRepositorioLocal()
        val vm = RepartidoresViewModel(
            repo, repo, SavedStateHandle()
        )

        vm.cambiarNombre("Luis")
        vm.registrarRepartidor()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.repartidoresRegistrados.value.isEmpty())
    }

    @Test
    fun actualizaDespachosDesdeRepositorioCompartido() = runTest {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarCliente(
            Cliente("Ana", "Calle 1", "123456", "ana@ejemplo.cl")
        )

        repo.registrarProducto(
            Producto("Pizza", 12000.0, emptyMap())
        )

        val pedido = repo.registrarPedido(1, listOf(1))

        repo.actualizarEstadoPedido(
            pedido.id,
            EstadoPedido.EN_PREPARACION
        )

        val vm = RepartidoresViewModel(
            repo, repo, SavedStateHandle()
        )

        repo.registrarRepartidor(
            com.example.pizzeriaapp.model.Repartidor(
                "Luis Soto", "12345678"
            )
        )

        repo.asignarRepartidor(pedido.id, 1)

        vm.actualizarDespacho(pedido.id, EstadoPedido.EN_CAMINO)
        dispatcher.scheduler.runCurrent()

        assertEquals(
            EstadoPedido.EN_CAMINO,
            repo.pedidosRegistrados.value.single().estado
        )

        vm.actualizarDespacho(pedido.id, EstadoPedido.ENTREGADO)
        dispatcher.scheduler.runCurrent()

        assertEquals(
            EstadoPedido.ENTREGADO,
            repo.pedidosRegistrados.value.single().estado
        )
    }
}
