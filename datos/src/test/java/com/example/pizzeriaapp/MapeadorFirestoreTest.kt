package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.MapeadorFirestore
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class MapeadorFirestoreTest {

    @Test
    fun conservaDatosDelClientePersistido() {
        val cliente = Cliente(
            "Ana",
            "Calle 123",
            "56912345678",
            "ana@ejemplo.cl",
            id = 15
        )

        val recuperado = MapeadorFirestore.cliente(
            MapeadorFirestore.cliente(cliente)
        )

        assertEquals(15, recuperado.id)
        assertEquals(cliente.nombre, recuperado.nombre)
        assertEquals(cliente.direccion, recuperado.direccion)
        assertEquals(cliente.telefono, recuperado.telefono)
        assertEquals(cliente.correo, recuperado.correo)
    }

    @Test
    fun conservaPedidoEstadoProductosYTotal() {
        val cliente = Cliente(
            "Ana",
            "Calle 1",
            "123456",
            "ana@ejemplo.cl",
            id = 3
        )

        val producto = Producto(
            "Pizza Pepperoni",
            12000.0,
            mapOf("Queso" to 2),
            id = 5
        )

        val pedido = Pedido(
            id = 8,
            cliente = cliente,
            productos = listOf(producto, producto),
            notas = "Sin cebolla",
            fecha = LocalDate.of(2026, 12, 17),
            estado = EstadoPedido.EN_PREPARACION
        )

        val recuperado = MapeadorFirestore.pedido(
            MapeadorFirestore.pedido(pedido)
        )

        assertEquals(pedido.id, recuperado.id)
        assertEquals(3, recuperado.cliente.id)
        assertEquals(listOf(5, 5), recuperado.productos.map { it.id })
        assertEquals(pedido.notas, recuperado.notas)
        assertEquals(pedido.fecha, recuperado.fecha)
        assertEquals(pedido.estado, recuperado.estado)
        assertEquals(
            pedido.calcularTotal(),
            recuperado.calcularTotal(),
            0.001
        )
        assertEquals(
            mapOf("Queso" to 2),
            recuperado.productos.first().ingredientes
        )
    }
}
