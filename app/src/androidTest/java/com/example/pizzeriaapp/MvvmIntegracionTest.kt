package com.example.pizzeriaapp

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pizzeriaapp.model.Cliente
import org.junit.rules.ExternalResource
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.PedidosViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MvvmIntegracionTest {

    @get:Rule(order = 0)
    val aislamiento = object : ExternalResource() {

        override fun before() {
            val aplicacion =
                ApplicationProvider.getApplicationContext<
                    PizzeriaApplicationPruebas>()

            InstrumentationRegistry.getInstrumentation()
                .runOnMainSync {
                    aplicacion.reiniciarRepositorio()
                }
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    // ======================================
    // COMPONENTES REUTILIZABLES
    // ======================================

    private fun esperarTexto(texto: String) {
        compose.waitUntil(timeoutMillis = 10000) {
            compose.onAllNodesWithText(texto)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        compose.waitForIdle()
    }

    private fun esperarAusencia(texto: String) {
        compose.waitUntil(timeoutMillis = 10000) {
            compose.onAllNodesWithText(texto)
                .fetchSemanticsNodes()
                .isEmpty()
        }
    }

    private fun esperarCargaInicial() {
        esperarTexto("Resumen de registros")
        esperarAusencia("Cargando datos...")
    }

    private fun navegar(pantalla: String) {
        compose.onNodeWithContentDescription(
            "Abrir menú de navegación"
        ).performClick()

        compose.onNodeWithText(
            pantalla
        ).performClick()

        esperarTexto("PizzeriaApp - $pantalla")

        compose.waitForIdle()
    }

    private fun campo(etiqueta: String) =
        compose.onNode(
            hasSetTextAction() and hasText(etiqueta)
        )

    private fun escribir(
        etiqueta: String,
        valor: String
    ) {
        campo(etiqueta)
            .performScrollTo()
            .performTextReplacement(valor)
    }

    private fun verificarCampo(
        etiqueta: String,
        valor: String
    ) {
        campo(etiqueta)
            .performScrollTo()
            .assertTextContains(valor)
    }

    private fun verificarCampoVacio(
        etiqueta: String
    ) {
        campo(etiqueta).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                AnnotatedString("")
            )
        )
    }

    private fun presionarBoton(texto: String) {
        Espresso.closeSoftKeyboard()

        compose.onNode(
            hasText(texto) and hasClickAction()
        )
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
    }

    private fun registrarClienteValido() {
        navegar("Clientes")

        escribir("Nombre", "Ana Perez")
        escribir("Dirección", "Avenida Central 123")
        escribir("Teléfono", "56912345678")
        escribir("Correo", "ana@ejemplo.cl")

        presionarBoton("Registrar cliente")

        esperarTexto("Cliente registrado.")
    }

    private fun registrarProductoValido() {
        navegar("Productos")

        escribir(
            "Nombre del producto",
            "Pizza Pepperoni"
        )

        escribir("Precio en CLP", "12000")

        presionarBoton("Registrar producto")

        esperarTexto("Producto registrado.")
    }

    private fun seleccionarPedidoValido() {
        compose.onNodeWithTag("cliente-1")
            .performScrollTo()
            .performClick()

        compose.onNodeWithTag("agregar-producto-1")
            .performScrollTo()
            .performClick()
    }

    private fun registrarPedidoValido() {
        navegar("Pedidos")

        seleccionarPedidoValido()
        presionarBoton("Registrar pedido")

        esperarTexto("Pedido registrado.")
        esperarAusencia("Generando pedido...")
    }

    private fun verificarResumen(
        clientes: Int,
        pedidos: Int,
        ultimoCliente: String
    ) {
        esperarTexto("Resumen de registros")

        compose.onNodeWithText(
            "Clientes registrados: $clientes"
        ).assertIsDisplayed()

        compose.onNodeWithText(
            "Pedidos realizados: $pedidos"
        ).assertIsDisplayed()

        compose.onNodeWithText(
            "Último cliente registrado: $ultimoCliente"
        ).assertIsDisplayed()
    }

    // ======================================
    // INT-07: REPOSITORIO DE APPLICATION
    // ======================================

    @Test
    fun comparteRepositorioDeAplicacionConLaInterfaz() {
        esperarCargaInicial()

        verificarResumen(
            clientes = 0,
            pedidos = 0,
            ultimoCliente = "Sin registros"
        )

        registrarClienteValido()

        val aplicacion =
            ApplicationProvider.getApplicationContext<
                PizzeriaApplicationPruebas>()

        compose.runOnIdle {
            val repositorio = aplicacion.repositorio

            assertEquals(
                1,
                repositorio.resumen.value.totalClientes
            )

            assertEquals(
                "Ana Perez",
                repositorio.resumen.value.ultimoCliente
            )

            repositorio.registrarCliente(
                Cliente(
                    nombre = "Luis Soto",
                    direccion = "Calle de prueba",
                    telefono = "56912345678",
                    correo = "luis@ejemplo.cl"
                )
            )
        }

        navegar("Inicio")

        verificarResumen(
            clientes = 2,
            pedidos = 0,
            ultimoCliente = "Luis Soto"
        )

        compose.activityRule.scenario.recreate()

        esperarTexto("Resumen de registros")

        verificarResumen(
            clientes = 2,
            pedidos = 0,
            ultimoCliente = "Luis Soto"
        )
    }

    // ======================================
    // INT-01: INICIO Y NAVEGACION
    // ======================================

    @Test
    fun inicioYNavegacionEntrePantallas() {
        esperarCargaInicial()

        verificarResumen(
            clientes = 0,
            pedidos = 0,
            ultimoCliente = "Sin registros"
        )

        compose.onNodeWithText(
            "Total de ejemplo",
            substring = true
        ).assertDoesNotExist()

        navegar("Clientes")

        campo("Nombre").assertIsDisplayed()

        navegar("Productos")

        campo(
            "Nombre del producto"
        ).assertIsDisplayed()

        navegar("Pedidos")

        compose.onNode(
            hasText("Registrar pedido") and
                hasClickAction()
        ).assertIsDisplayed()

        val actividad = compose.activity

        compose.runOnIdle {
            actividad.onBackPressedDispatcher
                .onBackPressed()
        }

        esperarTexto("PizzeriaApp - Inicio")

        verificarResumen(
            clientes = 0,
            pedidos = 0,
            ultimoCliente = "Sin registros"
        )
    }

    // ======================================
    // INT-02: VALIDACIONES Y MENSAJES
    // ======================================

    @Test
    fun rechazaPedidosSinRequisitosYAislaErrores() {
        esperarCargaInicial()

        navegar("Pedidos")

        presionarBoton("Registrar pedido")

        esperarTexto(
            "Primero registra un cliente."
        )

        navegar("Clientes")

        compose.onNodeWithText(
            "Primero registra un cliente."
        ).assertDoesNotExist()

        navegar("Pedidos")

        compose.onNodeWithText(
            "Primero registra un cliente."
        ).assertDoesNotExist()

        registrarClienteValido()

        navegar("Pedidos")

        presionarBoton("Registrar pedido")

        esperarTexto(
            "Primero registra un producto."
        )

        navegar("Inicio")

        compose.onNodeWithText(
            "Primero registra un producto."
        ).assertDoesNotExist()

        verificarResumen(
            clientes = 1,
            pedidos = 0,
            ultimoCliente = "Ana Perez"
        )
    }

    // ======================================
    // INT-03: FLUJO COMPLETO
    // ======================================

    @Test
    fun registraClienteProductoYPedidoActualizandoResumen() {
        esperarCargaInicial()

        registrarClienteValido()

        verificarCampoVacio("Nombre")
        verificarCampoVacio("Dirección")
        verificarCampoVacio("Teléfono")
        verificarCampoVacio("Correo")

        navegar("Inicio")

        verificarResumen(
            clientes = 1,
            pedidos = 0,
            ultimoCliente = "Ana Perez"
        )

        navegar("Productos")

        escribir(
            "Nombre del producto",
            "Pizza Pepperoni"
        )

        escribir("Precio en CLP", "-500")

        presionarBoton("Registrar producto")

        esperarTexto(
            "El precio del producto debe ser valido y no negativo."
        )

        verificarCampo(
            "Nombre del producto",
            "Pizza Pepperoni"
        )

        verificarCampo(
            "Precio en CLP",
            "-500"
        )

        escribir("Precio en CLP", "12000")

        presionarBoton("Registrar producto")

        esperarTexto("Producto registrado.")

        verificarCampoVacio(
            "Nombre del producto"
        )

        verificarCampoVacio("Precio en CLP")

        registrarPedidoValido()

        navegar("Inicio")

        verificarResumen(
            clientes = 1,
            pedidos = 1,
            ultimoCliente = "Ana Perez"
        )

        compose.onNodeWithText(
            "Pedido registrado."
        ).assertDoesNotExist()
    }

    // ======================================
    // INT-04: ESTADO DE FORMULARIOS
    // ======================================

    @Test
    fun conservaFormulariosYLimpiaMensajesAlNavegar() {
        esperarCargaInicial()

        navegar("Clientes")

        escribir("Nombre", "Carlos Soto")
        escribir("Dirección", "Avenida Norte 456")

        presionarBoton("Registrar cliente")

        esperarTexto(
            "Completa todos los datos del cliente."
        )

        navegar("Productos")

        compose.onNodeWithText(
            "Completa todos los datos del cliente."
        ).assertDoesNotExist()

        escribir(
            "Nombre del producto",
            "Pizza Vegetariana"
        )

        escribir("Precio en CLP", "abc")

        presionarBoton("Registrar producto")

        esperarTexto(
            "Ingresa un precio numerico valido."
        )

        navegar("Clientes")

        verificarCampo("Nombre", "Carlos Soto")

        verificarCampo(
            "Dirección",
            "Avenida Norte 456"
        )

        compose.onNodeWithText(
            "Completa todos los datos del cliente."
        ).assertDoesNotExist()

        compose.onNodeWithText(
            "Ingresa un precio numerico valido."
        ).assertDoesNotExist()

        navegar("Productos")

        verificarCampo(
            "Nombre del producto",
            "Pizza Vegetariana"
        )

        verificarCampo("Precio en CLP", "abc")

        compose.onNodeWithText(
            "Ingresa un precio numerico valido."
        ).assertDoesNotExist()

        navegar("Inicio")

        verificarResumen(
            clientes = 0,
            pedidos = 0,
            ultimoCliente = "Sin registros"
        )
    }

    // ======================================
    // INT-05: RECREACION DE ACTIVITY
    // ======================================

    @Test
    fun conservaRegistrosYFormulariosAlRecrearActivity() {
        esperarCargaInicial()

        registrarClienteValido()
        registrarProductoValido()
        registrarPedidoValido()

        navegar("Productos")

        escribir(
            "Nombre del producto",
            "Pizza Vegetariana"
        )

        escribir("Precio en CLP", "15000")

        Espresso.closeSoftKeyboard()

        navegar("Clientes")

        escribir("Nombre", "Carlos Soto")
        escribir("Dirección", "Avenida Norte 456")

        Espresso.closeSoftKeyboard()

        // Recreacion sin finalizar el proceso.

        compose.activityRule.scenario.recreate()

        esperarTexto("PizzeriaApp - Clientes")

        verificarCampo("Nombre", "Carlos Soto")

        verificarCampo(
            "Dirección",
            "Avenida Norte 456"
        )

        navegar("Productos")

        verificarCampo(
            "Nombre del producto",
            "Pizza Vegetariana"
        )

        verificarCampo(
            "Precio en CLP",
            "15000"
        )

        navegar("Inicio")

        verificarResumen(
            clientes = 1,
            pedidos = 1,
            ultimoCliente = "Ana Perez"
        )

        // Verificar que los ViewModels conservan
        // su acceso al mismo repositorio.

        registrarPedidoValido()

        navegar("Inicio")

        verificarResumen(
            clientes = 1,
            pedidos = 2,
            ultimoCliente = "Ana Perez"
        )
    }

    // ======================================
    // INT-06: MENSAJES ASINCRONOS
    // ======================================

    @Test
    fun descartaMensajeAsincronoAlAbandonarPedidos() {
        esperarCargaInicial()

        registrarClienteValido()
        registrarProductoValido()

        navegar("Pedidos")

        val actividad = compose.activity

        // Iniciar la operacion y navegar dentro
        // del mismo turno del hilo principal.
        // Evita depender de la velocidad del AVD.

        compose.runOnIdle {
            val proveedor = ViewModelProvider(
                actividad
            )

            val pedidos = proveedor[
                PedidosViewModel::class.java
            ]

            val inicio = proveedor[
                MainViewModel::class.java
            ]

            pedidos.seleccionarCliente(1)
            pedidos.agregarProducto(1)
            pedidos.registrarPedido()

            assertEquals(
                "Generando pedido...",
                inicio.progreso.value
            )

            actividad.onBackPressedDispatcher
                .onBackPressed()
        }

        esperarTexto("PizzeriaApp - Inicio")

        esperarAusencia("Generando pedido...")

        esperarTexto("Pedidos realizados: 1")

        verificarResumen(
            clientes = 1,
            pedidos = 1,
            ultimoCliente = "Ana Perez"
        )

        compose.onNodeWithText(
            "Pedido registrado."
        ).assertDoesNotExist()

        navegar("Pedidos")

        compose.onNodeWithText(
            "Pedido registrado."
        ).assertDoesNotExist()

        // Una operacion posterior debe poder
        // mostrar normalmente su confirmacion.

        seleccionarPedidoValido()
        presionarBoton("Registrar pedido")

        esperarTexto("Pedido registrado.")

        navegar("Inicio")

        verificarResumen(
            clientes = 1,
            pedidos = 2,
            ultimoCliente = "Ana Perez"
        )
    }
}
