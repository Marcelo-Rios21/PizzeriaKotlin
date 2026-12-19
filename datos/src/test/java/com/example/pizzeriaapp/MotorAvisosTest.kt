package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.*
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class MotorAvisosTest {

    private val ahora = 1800000000000L

    private fun pedido(
        estado: EstadoPedido = EstadoPedido.PENDIENTE,
        entrega: Long? = null
    ) = PedidoPortal(
        id = 1,
        clienteId = 1,
        fecha = LocalDate.of(2026, 12, 18),
        estado = estado,
        productos = emptyList(),
        total = 12000.0,
        preferenciasEntrega = null,
        entregaEstimadaMillis = entrega,
        archivado = false,
        revision = 1,
        actividad = emptyList()
    )

    @Test
    fun generaAvisoParaPedidoNuevo() {
        val avisos = MotorAvisos.generar(
            listOf(pedido()), emptyList(),
            emptyMap(), false, ahora
        )

        assertEquals(TipoAviso.PEDIDO, avisos.single().tipo)
    }

    @Test
    fun noNotificaEstadosSinCambios() {
        val avisos = MotorAvisos.generar(
            listOf(pedido()), emptyList(),
            mapOf(1 to "PENDIENTE"), true, ahora
        )

        assertTrue(avisos.isEmpty())
    }

    @Test
    fun informaCambioDeEstado() {
        val avisos = MotorAvisos.generar(
            listOf(pedido(EstadoPedido.EN_CAMINO)),
            emptyList(),
            mapOf(1 to "EN_PREPARACION"), true, ahora
        )

        assertEquals(
            "pedido-1-EN_CAMINO",
            avisos.single().clave
        )
    }

    @Test
    fun noGeneraAvisosHistoricosAlPrimerIngreso() {
        val avisos = MotorAvisos.generar(
            listOf(pedido(EstadoPedido.ENTREGADO)),
            emptyList(),
            emptyMap(), false, ahora
        )

        assertTrue(avisos.isEmpty())
    }

    @Test
    fun alertaCuandoSeAproximaLaEntrega() {
        val avisos = MotorAvisos.generar(
            listOf(
                pedido(
                    EstadoPedido.EN_CAMINO,
                    ahora + 5 * 60 * 1000L
                )
            ),
            emptyList(),
            mapOf(1 to "EN_CAMINO"),
            true,
            ahora
        )

        assertEquals(TipoAviso.PROXIMIDAD, avisos.single().tipo)
    }

    @Test
    fun recuerdaSiSeAlcanzaLaHoraEstimada() {
        val avisos = MotorAvisos.generar(
            listOf(pedido(entrega = ahora - 1000)),
            emptyList(),
            mapOf(1 to "PENDIENTE"),
            true,
            ahora
        )

        assertEquals(TipoAviso.RECORDATORIO, avisos.single().tipo)
    }

    @Test
    fun soloGeneraAvisosDePromocionesVigentes() {
        val vigente = PromocionPortal.crear(
            "p1", "Oferta", "Promocion especial", 1, ahora
        )

        val vencida = PromocionPortal.crear(
            "p2", "Anterior", "Oferta anterior",
            1, ahora - 172800000L
        )

        val avisos = MotorAvisos.generar(
            emptyList(),
            listOf(vigente, vencida),
            emptyMap(),
            true,
            ahora
        )

        assertEquals("promocion-p1", avisos.single().clave)
    }

    @Test
    fun clienteNoRecibePromocionesDesactivadas() = runBlocking {
        val repo = PizzeriaRepositorioLocal()

        val usuario = SesionUsuario(
            "cliente-test",
            "cliente@ejemplo.cl",
            RolUsuario.CLIENTE,
            1
        )

        repo.publicarPromocion(
            "Oferta de prueba",
            "Promocion especial",
            7
        )

        val inicial = repo.observarPromociones(usuario).first()
            as EstadoPromociones.Disponible

        assertEquals(1, inicial.promociones.size)

        repo.desactivarPromocion(inicial.promociones.single().id)

        val final = repo.observarPromociones(usuario).first()
            as EstadoPromociones.Disponible

        assertTrue(final.promociones.isEmpty())
    }
}
