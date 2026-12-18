package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CrudCatalogosTest {

    private fun cliente(
        direccion: String = "Calle 1",
        id: Int = 0
    ) = Cliente(
        "Ana", direccion, "123456",
        "ana@ejemplo.cl", id, "Sin aceitunas"
    )

    private fun producto(
        precio: Double = 12000.0,
        id: Int = 0
    ) = Producto(
        "Pepperoni", precio, mapOf("Queso" to 2),
        "pizza", id, "Familiar"
    )

    @Test
    fun crudClientesSinReutilizarIdentificadores() = runBlocking {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarCliente(cliente())
        repo.actualizarCliente(cliente("Calle 2", 1))

        assertEquals(
            "Calle 2",
            repo.clientesRegistrados.value.single().direccion
        )

        repo.eliminarCliente(1)
        assertTrue(repo.clientesRegistrados.value.isEmpty())

        repo.registrarCliente(cliente())
        assertEquals(2, repo.clientesRegistrados.value.single().id)
    }

    @Test
    fun crudProductosConPrecioIngredientesYTamano() = runBlocking {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarProducto(producto())
        repo.actualizarProducto(producto(15000.0, 1))

        val actualizado = repo.productosRegistrados.value.single()

        assertEquals(15000.0, actualizado.precio, 0.001)
        assertEquals("Familiar", actualizado.tamano)
        assertEquals(mapOf("Queso" to 2), actualizado.ingredientes)

        repo.eliminarProducto(1)
        repo.registrarProducto(producto())

        assertEquals(2, repo.productosRegistrados.value.single().id)
    }

    @Test
    fun crudRepartidoresConIdentificadorPermanente() = runBlocking {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarRepartidor(Repartidor("Luis", "123"))
        repo.actualizarRepartidor(Repartidor("Luis", "456", 1))

        assertEquals(
            "456",
            repo.repartidoresRegistrados.value.single().contacto
        )

        repo.eliminarRepartidor(1)
        repo.registrarRepartidor(Repartidor("Maria", "789"))

        assertEquals(
            2,
            repo.repartidoresRegistrados.value.single().posicion
        )
    }

    @Test
    fun mantieneInstantaneasDePedidosAnteriores() = runBlocking {
        val repo = PizzeriaRepositorioLocal()

        repo.registrarCliente(cliente())
        repo.registrarProducto(producto())

        val pedido = repo.registrarPedido(1, listOf(1))

        repo.actualizarCliente(cliente("Calle 2", 1))
        repo.actualizarProducto(producto(15000.0, 1))
        repo.eliminarCliente(1)
        repo.eliminarProducto(1)

        val historico = repo.pedidosRegistrados.value.single()

        assertEquals(pedido.id, historico.id)
        assertEquals("Calle 1", historico.cliente.direccion)
        assertEquals(
            12000.0,
            historico.productos.single().precio,
            0.001
        )
    }

    @Test
    fun rechazaModificarOEliminarRegistrosInexistentes() = runBlocking {
        val repo = PizzeriaRepositorioLocal()

        assertTrue(runCatching {
            repo.actualizarCliente(cliente(id = 99))
        }.exceptionOrNull() is IllegalArgumentException)

        assertTrue(runCatching {
            repo.eliminarProducto(99)
        }.exceptionOrNull() is IllegalArgumentException)

        assertTrue(runCatching {
            repo.eliminarRepartidor(99)
        }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun interpretaDocumentosFirestoreAnteriores() {
        val datosCliente = MapeadorFirestore.cliente(cliente(id = 1))
        val datosProducto = MapeadorFirestore.producto(producto(id = 1))

        val anteriorCliente = MapeadorFirestore.cliente(
            datosCliente - "preferenciasCompra"
        )

        val anteriorProducto = MapeadorFirestore.producto(
            datosProducto - "tamano"
        )

        assertEquals("", anteriorCliente.preferenciasCompra)
        assertEquals("Sin especificar", anteriorProducto.tamano)

        assertEquals(
            cliente(id = 1),
            MapeadorFirestore.cliente(datosCliente)
        )

        assertEquals(
            producto(id = 1),
            MapeadorFirestore.producto(datosProducto)
        )
    }
}
