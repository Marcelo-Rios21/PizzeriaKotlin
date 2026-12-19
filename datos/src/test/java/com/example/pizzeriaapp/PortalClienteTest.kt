package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PortalClienteTest {

    private fun cuenta(
        id: Int? = 1,
        rol: RolUsuario = RolUsuario.CLIENTE
    ) = SesionUsuario(
        uid = "cliente-pruebas",
        correo = "cliente@ejemplo.cl",
        rol = rol,
        clienteId = id
    )

    private suspend fun preparar(): PizzeriaRepositorioLocal {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarCliente(
            Cliente("Ana", "Calle 1", "123", "ana@ejemplo.cl")
        )

        repo.registrarCliente(
            Cliente("Luis", "Calle 2", "456", "luis@ejemplo.cl")
        )

        repo.registrarProducto(
            Producto(
                "Pepperoni",
                12000.0,
                mapOf("Queso" to 2),
                tamano = "Familiar"
            )
        )

        repo.registrarRepartidor(
            Repartidor("Mario", "789")
        )

        return repo
    }

    @Test
    fun portalDevuelveSoloPedidosDelCliente() = runBlocking {
        val repo = preparar()

        repo.registrarPedido(1, listOf(1))
        repo.registrarPedido(2, listOf(1))

        val estado = repo.observarPortal(cuenta()).first()
            as EstadoPortal.Disponible

        assertEquals(1, estado.pedidos.size)
        assertEquals(1, estado.pedidos.single().clienteId)
    }

    @Test
    fun cuentaSinVinculacionNoConsultaPedidos() = runBlocking {
        val repo = preparar()

        assertEquals(
            EstadoPortal.SinVinculo,
            repo.observarPortal(cuenta(null)).first()
        )
    }

    @Test
    fun personalNoUtilizaPortalComoCliente() = runBlocking {
        val repo = preparar()

        assertEquals(
            EstadoPortal.SinAcceso,
            repo.observarPortal(
                cuenta(rol = RolUsuario.PERSONAL)
            ).first()
        )
    }

    @Test
    fun proyeccionExcluyeDatosAdministrativos() = runBlocking {
        val repo = preparar()

        val pedido = repo.registrarPedido(1, listOf(1, 1))
        val asignado = repo.asignarRepartidor(pedido.id, 1)

        val portal = PedidoPortal.desde(asignado)
        val documento = MapeadorPortal.documento(portal)

        assertFalse(documento.containsKey("cliente"))
        assertFalse(documento.containsKey("repartidor"))
        assertFalse(documento.containsKey("notas"))
        assertFalse(documento.containsKey("historial"))
        assertFalse(documento.toString().contains("actorUid"))

        assertEquals(2, portal.productos.single().cantidad)
        assertEquals("Familiar", portal.productos.single().tamano)
    }

    @Test
    fun serializacionConservaDetallesDelPedido() = runBlocking {
        val repo = preparar()

        val pedido = repo.registrarPedido(
            1, listOf(1),
            preferenciasEntrega = "Tocar timbre",
            entregaEstimadaMillis = 1800000000000L
        )

        val esperado = PedidoPortal.desde(pedido)

        assertEquals(
            esperado,
            MapeadorPortal.pedido(
                MapeadorPortal.documento(esperado)
            )
        )
    }

    @Test
    fun conservaPedidosAnterioresEnHistorial() = runBlocking {
        val repo = preparar()
        val pedido = repo.registrarPedido(1, listOf(1))

        repo.eliminarPedido(pedido.id)

        val portal = repo.observarPortal(cuenta()).first()
            as EstadoPortal.Disponible

        assertTrue(portal.pedidos.single().archivado)
        assertFalse(portal.pedidos.single().estaEnCurso())
        assertEquals(
            "Pedido archivado.",
            portal.pedidos.single().actividad.last().detalle
        )
    }
}
