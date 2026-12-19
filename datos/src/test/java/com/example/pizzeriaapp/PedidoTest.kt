package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.Repartidor

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class PedidoTest {

    private fun crearCliente(id: Int = 0) = Cliente(
        "Ana",
        "Calle 1",
        "56911111111",
        "ana@ejemplo.cl",
        id = id
    )

    private fun crearPizza() = Producto(
        "Pepperoni",
        12000.0,
        mapOf("Masa" to 1, "Pepperoni" to 1)
    )

    @Test
    fun impideDespachoSinRepartidor() {
        val preparado = Pedido(
            id = 1,
            cliente = crearCliente(),
            productos = listOf(crearPizza()),
            estado = EstadoPedido.EN_PREPARACION
        )

        val error = assertThrows(
            IllegalStateException::class.java
        ) {
            preparado.cambiarEstado(EstadoPedido.EN_CAMINO)
        }

        assertEquals(
            "Debes asignar un repartidor antes de continuar el despacho.",
            error.message
        )

        assertEquals(
            EstadoPedido.EN_PREPARACION,
            preparado.estado
        )

        assertTrue(preparado.historial.isEmpty())
    }

    @Test
    fun validaTodasLasTransicionesDeEstado() {
        val permitidas = setOf(
            EstadoPedido.PENDIENTE to
                EstadoPedido.EN_PREPARACION,

            EstadoPedido.PENDIENTE to
                EstadoPedido.CANCELADO,

            EstadoPedido.EN_PREPARACION to
                EstadoPedido.EN_CAMINO,

            EstadoPedido.EN_PREPARACION to
                EstadoPedido.CANCELADO,

            EstadoPedido.EN_CAMINO to
                EstadoPedido.ENTREGADO
        )

        for (actual in EstadoPedido.entries) {
            for (destino in EstadoPedido.entries) {

                val pedido = Pedido(
                    id = 1,
                    cliente = crearCliente(),
                    productos = listOf(crearPizza()),
                    estado = actual,
                    repartidor = Repartidor("Luis", "12345678", posicion = 1)
                )

                if ((actual to destino) in permitidas) {
                    val actualizado =
                        pedido.cambiarEstado(destino)

                    assertEquals(
                        destino,
                        actualizado.estado
                    )
                } else {
                    assertThrows(
                        IllegalStateException::class.java
                    ) {
                        pedido.cambiarEstado(destino)
                    }
                }

                assertEquals(actual, pedido.estado)
            }
        }
    }

    @Test
    fun conservaDatosYProtegeColeccionAlCambiarEstado() {
        val pizza = crearPizza()
        val seleccion = mutableListOf(pizza, pizza)
        val cliente = crearCliente()
        val fecha = LocalDate.of(2026, 12, 10)

        val original = Pedido(
            id = 1,
            cliente = cliente,
            productos = seleccion,
            notas = "Sin cebolla",
            fecha = fecha
        )

        seleccion.clear()

        val actualizado = original.cambiarEstado(
            EstadoPedido.EN_PREPARACION
        )

        assertTrue(original !== actualizado)

        assertEquals(
            EstadoPedido.PENDIENTE,
            original.estado
        )

        assertEquals(
            EstadoPedido.EN_PREPARACION,
            actualizado.estado
        )

        assertEquals(original.id, actualizado.id)
        assertEquals(cliente, actualizado.cliente)
        assertEquals(fecha, actualizado.fecha)
        assertEquals("Sin cebolla", actualizado.notas)

        assertEquals(2, original.productos.size)
        assertEquals(2, actualizado.productos.size)

        assertThrows(
            UnsupportedOperationException::class.java
        ) {
            (actualizado.productos as MutableList<Producto>)
                .clear()
        }

        assertEquals(2, actualizado.productos.size)

        assertEquals(
            original.calcularTotal(),
            actualizado.calcularTotal(),
            0.001
        )

        assertEquals(
            original.descuentoPromocional,
            actualizado.descuentoPromocional,
            0.001
        )
    }

    @Test
    fun rechazaCombinarPedidosFueraDePendiente() {
        val cliente = crearCliente()
        val fecha = LocalDate.of(2026, 11, 14)

        val primero = Pedido(
            1,
            cliente,
            listOf(crearPizza()),
            fecha = fecha
        ).cambiarEstado(EstadoPedido.CANCELADO)

        val segundo = Pedido(
            2,
            cliente,
            listOf(crearPizza()),
            fecha = fecha
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            primero + segundo
        }

        assertEquals(
            EstadoPedido.CANCELADO,
            primero.estado
        )
    }

    @Test
    fun combinaPedidosDelMismoClienteRegistrado() {
        val fecha = LocalDate.of(2026, 11, 14)

        val primero = Pedido(
            id = 1,
            cliente = crearCliente(id = 1),
            productos = listOf(crearPizza()),
            fecha = fecha
        )

        val segundo = Pedido(
            id = 2,
            cliente = crearCliente(id = 1),
            productos = listOf(crearPizza()),
            fecha = fecha
        )

        val combinado = primero + segundo

        assertEquals(1, combinado.cliente.id)
        assertEquals(1, combinado.id)
        assertEquals(2, combinado.productos.size)
        assertEquals(24000.0, combinado.subtotal, 0.001)
        assertEquals(28560.0, combinado.calcularTotal(), 0.001)
        assertEquals(EstadoPedido.PENDIENTE, combinado.estado)
    }

    @Test
    fun rechazaCombinarClientesConIdsDiferentes() {
        val fecha = LocalDate.of(2026, 11, 14)

        val clienteA = crearCliente(id = 1)
        val clienteB = crearCliente(id = 2)

        // Los datos personales son iguales,
        // pero representan registros diferentes.
        assertFalse(clienteA == clienteB)

        val primero = Pedido(
            id = 1,
            cliente = clienteA,
            productos = listOf(crearPizza()),
            fecha = fecha
        )

        val segundo = Pedido(
            id = 2,
            cliente = clienteB,
            productos = listOf(crearPizza()),
            fecha = fecha
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            primero + segundo
        }

        assertEquals(1, primero.productos.size)
        assertEquals(1, segundo.productos.size)
    }

    @Test
    fun rechazaCombinarClienteRegistradoYNoRegistrado() {
        val fecha = LocalDate.of(2026, 11, 14)

        val registrado = Pedido(
            id = 1,
            cliente = crearCliente(id = 1),
            productos = listOf(crearPizza()),
            fecha = fecha
        )

        val noRegistrado = Pedido(
            id = 2,
            cliente = crearCliente(),
            productos = listOf(crearPizza()),
            fecha = fecha
        )

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            registrado + noRegistrado
        }

        assertThrows(
            IllegalArgumentException::class.java
        ) {
            noRegistrado + registrado
        }
    }

    @Test
    fun calculaPedidoSinDescuento() {
        val pedido = Pedido(
            1,
            crearCliente(),
            listOf(crearPizza()),
            fecha = LocalDate.of(2026, 11, 14)
        )

        assertEquals(12000.0, pedido.subtotal, 0.001)
        assertEquals(0.0, pedido.descuento, 0.001)
        assertFalse(pedido.promocionActiva)
        assertEquals(14280.0, pedido.calcularTotal(), 0.001)
    }

    @Test
    fun aplicaDescuentoPorCantidad() {
        val pedido = Pedido(
            2,
            crearCliente(),
            List(4) { crearPizza() },
            fecha = LocalDate.of(2026, 11, 14)
        )

        assertEquals(48000.0, pedido.subtotal, 0.001)
        assertEquals(4800.0, pedido.descuento, 0.001)
        assertEquals(51408.0, pedido.calcularTotal(), 0.001)
    }

    @Test
    fun aplicaPromocionDeDiciembre() {
        val pedido = Pedido(
            3,
            crearCliente(),
            List(4) { crearPizza() },
            fecha = LocalDate.of(2026, 12, 10)
        )

        assertTrue(pedido.promocionActiva)
        assertEquals(2160.0, pedido.descuentoPromocional, 0.001)
        assertEquals(48837.6, pedido.calcularTotal(), 0.001)
    }

    @Test
    fun combinaPedidosYActualizaEstado() {
        val cliente = crearCliente()
        val fecha = LocalDate.of(2026, 11, 14)

        val primero = Pedido(
            4,
            cliente,
            List(2) { crearPizza() },
            fecha = fecha
        )

        val segundo = Pedido(
            5,
            cliente,
            List(2) { crearPizza() },
            fecha = fecha
        )

        val combinado = primero + segundo

        assertEquals(4, combinado.productos.size)
        assertEquals(51408.0, combinado.calcularTotal(), 0.001)

        val repartidor = Repartidor("Luis", "56922222222")
        val preparado = combinado.cambiarEstado(
            EstadoPedido.EN_PREPARACION
        )

        val enCamino = repartidor.conId(1).entregarPedido(preparado)

        assertEquals(
            EstadoPedido.PENDIENTE,
            combinado.estado
        )

        assertEquals(
            EstadoPedido.EN_CAMINO,
            enCamino.estado
        )

        assertEquals(
            combinado.calcularTotal(),
            enCamino.calcularTotal(),
            0.001
        )
    }
}
