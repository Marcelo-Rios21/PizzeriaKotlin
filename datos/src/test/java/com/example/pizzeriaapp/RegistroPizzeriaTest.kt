package com.example.pizzeriaapp

import com.example.pizzeriaapp.local.RegistroPizzeria
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto

import java.time.LocalDate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegistroPizzeriaTest {

    private fun cliente(nombre: String) = Cliente(
        nombre,
        "Direccion de prueba",
        "56911111111",
        "$nombre@ejemplo.cl"
    )

    private fun producto() = Producto(
        "Pepperoni",
        12000.0,
        mapOf("Pepperoni" to 1)
    )

    @Test
    fun comienzaSinRegistros() {
        val resumen = RegistroPizzeria().resumen()

        assertEquals(0, resumen.totalClientes)
        assertEquals(0, resumen.totalPedidos)
        assertNull(resumen.ultimoCliente)
    }

    @Test
    fun actualizaResumenConClientesYPedidos() {
        val registro = RegistroPizzeria()

        registro.registrarCliente(cliente("Ana"))
        registro.registrarCliente(cliente("Luis"))
        registro.registrarProducto(producto())

        registro.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1),
            notas = null,
            fecha = LocalDate.of(2026, 11, 14)
        )

        val resumen = registro.resumen()

        assertEquals(2, resumen.totalClientes)
        assertEquals(1, resumen.totalPedidos)
        assertEquals("Luis", resumen.ultimoCliente)
    }

    @Test
    fun pedidoUtilizaClienteYProductosSeleccionados() {
        val registro = RegistroPizzeria()

        registro.registrarCliente(cliente("Ana"))
        registro.registrarCliente(cliente("Maria"))

        registro.registrarProducto(producto())

        registro.registrarProducto(
            Producto("Margarita", 10000.0, emptyMap())
        )

        registro.registrarProducto(
            Producto("Vegetariana", 15000.0, emptyMap())
        )

        val pedido = registro.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1, 1, 2),
            notas = null,
            fecha = LocalDate.of(2026, 11, 14)
        )

        assertEquals("Ana", pedido.cliente.nombre)
        assertEquals(1, pedido.cliente.id)

        assertEquals(
            listOf(1, 1, 2),
            pedido.productos.map { it.id }
        )

        assertEquals(40460.0, pedido.calcularTotal(), 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun impidePedidosSinCliente() {
        val registro = RegistroPizzeria()
        registro.registrarProducto(producto())
        registro.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1),
            notas = null,
            fecha = LocalDate.of(2026, 11, 14)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun impidePedidosSinProducto() {
        val registro = RegistroPizzeria()
        registro.registrarCliente(cliente("Ana"))
        registro.registrarPedido(
            clienteId = 1,
            productoIds = listOf(1),
            notas = null,
            fecha = LocalDate.of(2026, 11, 14)
        )
    }
}