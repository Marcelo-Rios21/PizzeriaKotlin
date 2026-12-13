package com.example.pizzeriaapp

import com.example.pizzeriaapp.local.RegistroPizzeria
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesModeloTest {

    @Test
    fun rechazaDatosObligatoriosDeClienteVacios() {
        val datosValidos = listOf(
            "Ana",
            "Calle 1",
            "56911111111",
            "ana@ejemplo.cl"
        )

        datosValidos.indices.forEach { indice ->
            val datos = datosValidos.toMutableList()
            datos[indice] = "   "

            assertThrows(IllegalArgumentException::class.java) {
                Cliente(
                    datos[0],
                    datos[1],
                    datos[2],
                    datos[3]
                )
            }
        }
    }

    @Test
    fun rechazaProductoSinNombre() {
        assertThrows(IllegalArgumentException::class.java) {
            Producto("   ", 12000.0, emptyMap())
        }
    }

    @Test
    fun rechazaPreciosInvalidos() {
        val precios = listOf(
            -1.0,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
        )

        precios.forEach { precio ->
            assertThrows(IllegalArgumentException::class.java) {
                Producto("Pepperoni", precio, emptyMap())
            }
        }

        val productoGratuito = Producto(
            "Producto gratuito",
            0.0,
            emptyMap()
        )

        assertEquals(0.0, productoGratuito.precio, 0.001)
    }

    @Test
    fun registraPedidoConFechaPromocionalControlada() {
        val registro = RegistroPizzeria()

        registro.registrarCliente(
            Cliente(
                "Ana",
                "Calle 1",
                "56911111111",
                "ana@ejemplo.cl"
            )
        )

        registro.registrarProducto(
            Producto(
                "Pepperoni",
                12000.0,
                emptyMap()
            )
        )

        val fecha = LocalDate.of(2026, 12, 7)
        val pedido = registro.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1),
            notas = null,
            fecha = fecha
        )

        assertEquals(fecha, pedido.fecha)
        assertTrue(pedido.promocionActiva)
        assertEquals(13566.0, pedido.calcularTotal(), 0.001)
    }
}
