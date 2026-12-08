package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsultaViewModelTest : EntornoViewModelTest() {

    private fun crearViewModel(
        repositorio: RepositorioPruebas,
        procesamiento: ProcesamientoPizzeria =
            ProcesamientoPizzeria(),
        estadoGuardado: SavedStateHandle =
            SavedStateHandle()
    ): ConsultaViewModel = controlar(
        ConsultaViewModel(
            repositorio,
            procesamiento,
            estadoGuardado
        )
    )

    @Test
    fun registraProductoValidoConPrecioDecimal() {
        val repositorio = RepositorioPruebas()
        val guardado = SavedStateHandle()

        val viewModel = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        viewModel.cambiarNombre(" Pizza Pepperoni ")
        viewModel.cambiarPrecio("12000,50")
        viewModel.registrarProducto()

        assertEquals(1, repositorio.productos.size)

        val producto = repositorio.productos.single()

        assertEquals("Pizza Pepperoni", producto.nombre)
        assertEquals(12000.50, producto.precio, 0.001)

        assertEquals(
            EstadoProducto(mensaje = "Producto registrado."),
            viewModel.producto.value
        )

        assertEquals("", guardado.get<String>("nombre"))
        assertEquals("", guardado.get<String>("precio"))
    }

    @Test
    fun rechazaProductoSinNombre() {
        val repositorio = RepositorioPruebas()
        val viewModel = crearViewModel(repositorio)

        viewModel.cambiarPrecio("12000")
        viewModel.registrarProducto()

        assertTrue(repositorio.productos.isEmpty())

        assertEquals(
            "Ingresa el nombre del producto.",
            viewModel.producto.value?.mensaje
        )

        assertEquals(
            "12000",
            viewModel.producto.value?.precio
        )
    }

    @Test
    fun rechazaPrecioNoNumericoSinPerderCampos() {
        val repositorio = RepositorioPruebas()
        val viewModel = crearViewModel(repositorio)

        viewModel.cambiarNombre("Pizza Pepperoni")
        viewModel.cambiarPrecio("abc")
        viewModel.registrarProducto()

        assertTrue(repositorio.productos.isEmpty())

        assertEquals(
            EstadoProducto(
                nombre = "Pizza Pepperoni",
                precio = "abc",
                mensaje = "Ingresa un precio numerico valido."
            ),
            viewModel.producto.value
        )
    }

    @Test
    fun rechazaPreciosInvalidosDelModelo() {
        val repositorio = RepositorioPruebas()
        val viewModel = crearViewModel(repositorio)

        viewModel.cambiarNombre("Pizza Pepperoni")

        for (precio in listOf("-500", "NaN", "Infinity")) {
            viewModel.cambiarPrecio(precio)
            viewModel.registrarProducto()

            assertTrue(repositorio.productos.isEmpty())

            assertEquals(
                precio,
                viewModel.producto.value?.precio
            )

            assertEquals(
                "El precio del producto debe ser valido y no negativo.",
                viewModel.producto.value?.mensaje
            )
        }
    }

    @Test
    fun recuperaFormularioYLimpiaSoloElMensaje() {
        val repositorio = RepositorioPruebas()
        val guardado = SavedStateHandle()

        val primero = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        primero.cambiarNombre("Pizza Vegetariana")
        primero.cambiarPrecio("abc")
        primero.registrarProducto()

        assertNotNull(primero.producto.value?.mensaje)

        val segundo = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        assertEquals(
            EstadoProducto(
                nombre = "Pizza Vegetariana",
                precio = "abc"
            ),
            segundo.producto.value
        )

        primero.limpiarMensaje()

        assertEquals(
            segundo.producto.value,
            primero.producto.value
        )

        assertTrue(repositorio.productos.isEmpty())
    }

    @Test
    fun impideRegistrarProductoDuranteProcesamiento() {
        val repositorio = RepositorioPruebas()
        val procesamiento = ProcesamientoPizzeria()

        val viewModel = crearViewModel(
            repositorio,
            procesamiento
        )

        viewModel.cambiarNombre("Pizza Pepperoni")
        viewModel.cambiarPrecio("12000")

        assertTrue(
            procesamiento.iniciar("Generando pedido...")
        )

        viewModel.registrarProducto()

        assertTrue(repositorio.productos.isEmpty())
        assertTrue(procesamiento.ocupado)

        assertEquals(
            "Pizza Pepperoni",
            viewModel.producto.value?.nombre
        )

        assertNull(viewModel.producto.value?.mensaje)

        procesamiento.finalizar()
    }
}
