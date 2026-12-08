package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest : EntornoViewModelTest() {

    private fun crearViewModel(
        repositorio: RepositorioPruebas,
        procesamiento: ProcesamientoPizzeria =
            ProcesamientoPizzeria(),
        estadoGuardado: SavedStateHandle =
            SavedStateHandle()
    ): RegistroViewModel = controlar(
        RegistroViewModel(
            repositorio,
            procesamiento,
            estadoGuardado,
            dispatcher
        )
    )

    private fun completarCliente(
        viewModel: RegistroViewModel
    ) {
        viewModel.cambiarNombre(" Ana Perez ")
        viewModel.cambiarDireccion(" Avenida Central 123 ")
        viewModel.cambiarTelefono(" 56912345678 ")
        viewModel.cambiarCorreo(" ana@ejemplo.cl ")
    }

    @Test
    fun registraClienteValidoYLimpiaFormulario() {
        val repositorio = RepositorioPruebas()
        val guardado = SavedStateHandle()

        val viewModel = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        completarCliente(viewModel)
        viewModel.registrarCliente()

        assertEquals(1, repositorio.clientes.size)

        val cliente = repositorio.clientes.single()

        assertEquals("Ana Perez", cliente.nombre)
        assertEquals("Avenida Central 123", cliente.direccion)
        assertEquals("56912345678", cliente.telefono)
        assertEquals("ana@ejemplo.cl", cliente.correo)

        assertEquals(
            EstadoCliente(mensaje = "Cliente registrado."),
            viewModel.cliente.value
        )

        assertEquals("", guardado.get<String>("nombre"))
        assertEquals("", guardado.get<String>("direccion"))
        assertEquals("", guardado.get<String>("telefono"))
        assertEquals("", guardado.get<String>("correo"))
    }

    @Test
    fun rechazaClienteIncompletoYConservaCampos() {
        val repositorio = RepositorioPruebas()
        val viewModel = crearViewModel(repositorio)

        viewModel.cambiarNombre("Ana Perez")
        viewModel.registrarCliente()

        assertTrue(repositorio.clientes.isEmpty())

        assertEquals(
            "Ana Perez",
            viewModel.cliente.value?.nombre
        )

        assertEquals(
            "Completa todos los datos del cliente.",
            viewModel.cliente.value?.mensaje
        )
    }

    @Test
    fun recuperaFormularioDesdeEstadoGuardado() {
        val repositorio = RepositorioPruebas()
        val guardado = SavedStateHandle()

        val primero = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        primero.cambiarNombre("Carlos Soto")
        primero.cambiarDireccion("Avenida Norte 456")
        primero.cambiarTelefono("123456")
        primero.cambiarCorreo("carlos@ejemplo.cl")

        val segundo = crearViewModel(
            repositorio,
            estadoGuardado = guardado
        )

        assertEquals(
            primero.cliente.value,
            segundo.cliente.value
        )

        assertTrue(repositorio.clientes.isEmpty())
    }

    @Test
    fun limpiaMensajeDeClienteSinEliminarFormulario() {
        val repositorio = RepositorioPruebas()
        val viewModel = crearViewModel(repositorio)

        viewModel.cambiarNombre("Carlos Soto")
        viewModel.registrarCliente()

        val antes = requireNotNull(viewModel.cliente.value)

        viewModel.limpiarMensajeCliente()

        assertEquals(
            antes.copy(mensaje = null),
            viewModel.cliente.value
        )

        assertTrue(repositorio.clientes.isEmpty())
    }

    @Test
    fun registraPedidoConProgresoYEvitaDuplicados() =
        runTest {

            val repositorio = RepositorioPruebas()
            val procesamiento = ProcesamientoPizzeria()

            val viewModel = crearViewModel(
                repositorio,
                procesamiento
            )

            viewModel.registrarPedido()
            viewModel.registrarPedido()

            assertEquals(
                "Generando pedido...",
                procesamiento.progreso.value
            )

            runCurrent()
            advanceTimeBy(799)
            runCurrent()

            assertEquals(1, repositorio.solicitudesPedido)
            assertTrue(procesamiento.ocupado)
            assertNull(viewModel.mensajePedido.value)

            advanceTimeBy(1)
            runCurrent()

            assertEquals(
                "Pedido registrado.",
                viewModel.mensajePedido.value
            )

            assertFalse(procesamiento.ocupado)
            assertNull(procesamiento.progreso.value)
        }

    @Test
    fun informaErrorDeNegocioYFinalizaProgreso() =
        runTest {

            val repositorio = RepositorioPruebas()
            val procesamiento = ProcesamientoPizzeria()

            repositorio.errorPedido = IllegalStateException(
                "Primero registra un cliente."
            )

            val viewModel = crearViewModel(
                repositorio,
                procesamiento
            )

            viewModel.registrarPedido()

            runCurrent()
            advanceTimeBy(800)
            runCurrent()

            assertEquals(
                "Primero registra un cliente.",
                viewModel.mensajePedido.value
            )

            assertFalse(procesamiento.ocupado)
        }

    @Test
    fun descartaMensajeAsincronoDePantallaAbandonada() =
        runTest {

            val repositorio = RepositorioPruebas()
            val procesamiento = ProcesamientoPizzeria()

            val viewModel = crearViewModel(
                repositorio,
                procesamiento
            )

            viewModel.registrarPedido()

            runCurrent()
            advanceTimeBy(100)
            runCurrent()

            viewModel.limpiarMensajePedido()

            advanceTimeBy(700)
            runCurrent()

            assertEquals(1, repositorio.solicitudesPedido)
            assertNull(viewModel.mensajePedido.value)
            assertFalse(procesamiento.ocupado)

            // Una nueva solicitud debe publicar su mensaje.

            viewModel.registrarPedido()

            runCurrent()
            advanceTimeBy(800)
            runCurrent()

            assertEquals(2, repositorio.solicitudesPedido)

            assertEquals(
                "Pedido registrado.",
                viewModel.mensajePedido.value
            )
        }

    @Test
    fun impideRegistrosDuranteProcesamientoCompartido() {
        val repositorio = RepositorioPruebas()
        val procesamiento = ProcesamientoPizzeria()

        val viewModel = crearViewModel(
            repositorio,
            procesamiento
        )

        completarCliente(viewModel)

        assertTrue(
            procesamiento.iniciar("Cargando datos...")
        )

        viewModel.registrarCliente()
        viewModel.registrarPedido()

        assertTrue(repositorio.clientes.isEmpty())
        assertEquals(0, repositorio.solicitudesPedido)
        assertTrue(procesamiento.ocupado)

        procesamiento.finalizar()
    }

    @Test
    fun controlaErrorInesperadoYLiberaProcesamiento() =
        runTest {

            val repositorio = RepositorioPruebas()
            val procesamiento = ProcesamientoPizzeria()

            repositorio.errorPedido =
                RuntimeException("Error simulado")

            val viewModel = crearViewModel(
                repositorio,
                procesamiento
            )

            viewModel.registrarPedido()

            runCurrent()
            advanceTimeBy(800)
            runCurrent()

            assertEquals(
                "No se pudo completar la operacion.",
                viewModel.mensajePedido.value
            )

            assertFalse(procesamiento.ocupado)
            assertNull(procesamiento.progreso.value)
        }
}
