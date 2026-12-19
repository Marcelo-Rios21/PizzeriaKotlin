package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SeguimientoPedidosTest {

    private suspend fun preparar(): PizzeriaRepositorioLocal {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarCliente(
            Cliente("Ana", "Calle 1", "123", "ana@ejemplo.cl")
        )

        repo.registrarProducto(
            Producto("Pepperoni", 12000.0, mapOf("Queso" to 1))
        )

        repo.registrarProducto(
            Producto("Margarita", 10000.0, emptyMap())
        )

        repo.registrarRepartidor(Repartidor("Luis", "456"))

        return repo
    }

    @Test
    fun registraEventoDeCreacionYDetallesEntrega() = runBlocking {
        val repo = preparar()

        val pedido = repo.registrarPedido(
            1, listOf(1),
            preferenciasEntrega = "Tocar timbre",
            entregaEstimadaMillis = 1800000000000L
        )

        assertEquals("Tocar timbre", pedido.preferenciasEntrega)
        assertEquals(
            1800000000000L,
            pedido.entregaEstimadaMillis
        )
        assertEquals(
            TipoEventoPedido.CREADO,
            pedido.historial.single().tipo
        )
    }

    @Test
    fun permiteEditarPedidoPendiente() = runBlocking {
        val repo = preparar()
        val original = repo.registrarPedido(1, listOf(1))

        val editado = repo.editarPedido(
            original.id, 1, listOf(2, 2),
            "Sin cebolla", "Entregar en porteria", null
        )

        assertEquals(original.id, editado.id)
        assertEquals(2, editado.productos.size)
        assertEquals(20000.0, editado.subtotal, 0.001)

        assertEquals(
            TipoEventoPedido.EDITADO,
            editado.historial.last().tipo
        )
    }

    @Test
    fun exigeRepartidorAntesDeIniciarDespacho() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        val preparado = repo.actualizarEstadoPedido(
            pedido.id, EstadoPedido.EN_PREPARACION
        )

        val error = runCatching {
            repo.actualizarEstadoPedido(
                pedido.id, EstadoPedido.EN_CAMINO
            )
        }.exceptionOrNull()

        org.junit.Assert.assertTrue(error is IllegalStateException)

        val conservado = repo.obtenerPedido(pedido.id)!!

        assertEquals(EstadoPedido.EN_PREPARACION, conservado.estado)
        assertEquals(preparado.historial, conservado.historial)

        repo.asignarRepartidor(pedido.id, 1)

        val despachado = repo.actualizarEstadoPedido(
            pedido.id, EstadoPedido.EN_CAMINO
        )

        assertEquals(EstadoPedido.EN_CAMINO, despachado.estado)
        assertEquals(1, despachado.repartidor?.posicion)
    }

    @Test
    fun registraAsignacionYCambiosDeEstado() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        repo.asignarRepartidor(pedido.id, 1)
        repo.actualizarEstadoPedido(
            pedido.id, EstadoPedido.EN_PREPARACION
        )
        repo.actualizarEstadoPedido(
            pedido.id, EstadoPedido.EN_CAMINO
        )

        val actualizado = repo.obtenerPedido(pedido.id)!!

        assertEquals("Luis", actualizado.repartidor?.nombre)

        assertEquals(
            listOf(
                TipoEventoPedido.CREADO,
                TipoEventoPedido.ASIGNADO,
                TipoEventoPedido.ESTADO,
                TipoEventoPedido.ESTADO
            ),
            actualizado.historial.map { it.tipo }
        )
    }

    @Test
    fun archivaSinPerderHistorialNiReutilizarId() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        repo.eliminarPedido(pedido.id)

        assertTrue(repo.pedidosRegistrados.value.isEmpty())
        assertEquals(0, repo.resumen.value.totalPedidos)

        val archivado = repo.pedidosArchivados.value.single()

        assertTrue(archivado.eliminado)
        assertEquals(
            TipoEventoPedido.ELIMINADO,
            archivado.historial.last().tipo
        )
        assertEquals(2, repo.registrarPedido(1, listOf(1)).id)
    }

    @Test
    fun impideEliminarPedidoEnPreparacion() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        repo.actualizarEstadoPedido(
            pedido.id, EstadoPedido.EN_PREPARACION
        )

        assertTrue(runCatching {
            repo.eliminarPedido(pedido.id)
        }.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun impideEditarPedidoQueYaInicioPreparacion() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        repo.actualizarEstadoPedido(
            pedido.id, EstadoPedido.EN_PREPARACION
        )

        assertTrue(runCatching {
            repo.editarPedido(
                pedido.id, 1, listOf(2), null, null, null
            )
        }.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun permiteLeerPedidoAnteriorSinHistorial() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        val antiguo = MapeadorFirestore.pedido(pedido) -
            setOf(
                "historial", "eliminado", "repartidor",
                "preferenciasEntrega", "entregaEstimadaMillis"
            )

        val recuperado = MapeadorFirestore.pedido(antiguo)

        assertFalse(recuperado.eliminado)
        assertNull(recuperado.repartidor)
        assertTrue(recuperado.historial.isEmpty())
        assertEquals(pedido.id, recuperado.id)
    }

    @Test
    fun conservaHistorialEnSerializacionFirestore() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        val asignado = repo.asignarRepartidor(pedido.id, 1)

        val recuperado = MapeadorFirestore.pedido(
            MapeadorFirestore.pedido(asignado)
        )

        assertEquals(asignado.historial, recuperado.historial)
        assertEquals(asignado.repartidor, recuperado.repartidor)
    }
}
