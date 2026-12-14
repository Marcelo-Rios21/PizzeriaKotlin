package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
            estadoGuardado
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
    fun impideRegistrarClienteDuranteProcesamientoCompartido() {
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

        assertTrue(repositorio.clientes.isEmpty())
        assertTrue(procesamiento.ocupado)

        procesamiento.finalizar()
    }

}
