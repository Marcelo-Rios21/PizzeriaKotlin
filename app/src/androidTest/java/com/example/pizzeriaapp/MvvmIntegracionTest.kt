package com.example.pizzeriaapp

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.EstadoPedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MvvmIntegracionTest {

    private val aplicacion
        get() = ApplicationProvider.getApplicationContext<
            PizzeriaApplicationPruebas>()

    @get:Rule(order = 0)
    val aislamiento = object : ExternalResource() {

        override fun before() {
            InstrumentationRegistry.getInstrumentation()
                .runOnMainSync {
                    aplicacion.reiniciarRepositorio()
                }
        }

        override fun after() {
            InstrumentationRegistry.getInstrumentation()
                .runOnMainSync {
                    val monitor = ActivityLifecycleMonitorRegistry
                        .getInstance()

                    listOf(
                        Stage.RESUMED,
                        Stage.STARTED,
                        Stage.PAUSED,
                        Stage.STOPPED
                    ).flatMap {
                        monitor.getActivitiesInStage(it)
                    }.distinct().forEach {
                        if (!it.isFinishing) it.finish()
                    }
                }
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun esperar(texto: String) {
        compose.waitUntil(10000) {
            try {
                compose.onAllNodesWithText(texto)
                    .fetchSemanticsNodes().isNotEmpty()
            } catch (error: IllegalStateException) {
                if (error.message?.startsWith(
                    "No compose hierarchies found"
                ) == true) {
                    false
                } else {
                    throw error
                }
            }
        }

        compose.waitForIdle()
    }

    private fun abrir(nombre: String) {
        esperar("PizzeriaApp - Inicio")

        compose.onNode(
            hasText(nombre) and hasClickAction()
        ).performScrollTo().performClick()

        esperar("PizzeriaApp - $nombre")
    }

    private fun volver() {
        Espresso.closeSoftKeyboard()

        compose.onNodeWithText("Volver").performClick()

        esperar("PizzeriaApp - Inicio")
    }

    private fun escribir(etiqueta: String, texto: String) {
        compose.onNode(
            hasSetTextAction() and hasText(etiqueta)
        ).performScrollTo().performTextReplacement(texto)
    }

    private fun pulsar(texto: String) {
        Espresso.closeSoftKeyboard()

        compose.onNode(
            hasText(texto) and hasClickAction()
        ).performScrollTo().performClick()
    }

    private fun registroCliente() {
        abrir("Clientes")

        escribir("Nombre", "Ana Perez")
        escribir("Dirección", "Avenida Central 123")
        escribir("Teléfono", "56912345678")
        escribir("Correo", "ana@ejemplo.cl")

        pulsar("Registrar cliente")
        esperar("Cliente registrado.")

        volver()
    }

    private fun registroProducto() {
        abrir("Productos")

        escribir("Nombre del producto", "Pizza Pepperoni")
        escribir("Precio en CLP", "12000")

        pulsar("Registrar producto")
        esperar("Producto registrado.")

        volver()
    }

    private fun elementoPedido(tag: String): SemanticsNodeInteraction {
        compose.onNodeWithTag("lista-pedidos")
            .performScrollToNode(hasTestTag(tag))

        return compose.onNodeWithTag(tag)
    }

    private fun prepararCatalogos() {
        compose.runOnIdle {
            runBlocking {
                aplicacion.repositorio.registrarCliente(
                    Cliente("Ana Perez", "Calle 1", "123456", "ana@ejemplo.cl")
                )

                aplicacion.repositorio.registrarProducto(
                    Producto("Pizza Pepperoni", 12000.0, emptyMap())
                )
            }
        }
    }

    private fun seleccionarPedido() {
        elementoPedido("cliente-1").performClick()
        elementoPedido("agregar-producto-1").performClick()
    }

    @Test
    fun inicioYNavegacionEntreActivities() {
        esperar("Resumen de registros")

        compose.onNodeWithContentDescription(
            "Logo PizzeriaApp"
        ).assertExists()

        val destinos = listOf(
            "Clientes" to ClientesActivity::class.java,
            "Productos" to ProductosActivity::class.java,
            "Pedidos" to PedidosActivity::class.java,
            "Repartidores" to RepartidoresActivity::class.java
        )

        destinos.forEach { (nombre, clase) ->
            abrir(nombre)

            compose.runOnIdle {
                val activas = ActivityLifecycleMonitorRegistry
                    .getInstance()
                    .getActivitiesInStage(Stage.RESUMED)

                assertTrue(activas.any { clase.isInstance(it) })
            }

            volver()
        }
    }

    @Test
    fun registraClienteProductoYPedidoActualizandoResumen() {
        registroCliente()
        registroProducto()

        abrir("Pedidos")
        seleccionarPedido()

        elementoPedido("agregar-producto-1").performClick()
        elementoPedido("confirmar-pedido")
            .assertIsEnabled().performClick()

        esperar("Pedido registrado.")

        compose.runOnIdle {
            val pedido =
                aplicacion.repositorio.pedidosRegistrados.value.single()

            assertEquals(2, pedido.productos.size)
            assertEquals(1, pedido.cliente.id)
        }

        volver()

        esperar("Clientes registrados: 1")
        esperar("Pedidos realizados: 1")
    }

    @Test
    fun validaPedidoEnTiempoReal() {
        abrir("Pedidos")

        elementoPedido("confirmar-pedido").assertIsNotEnabled()

        compose.runOnIdle {
            runBlocking {
                aplicacion.repositorio.registrarCliente(
                    Cliente("Ana", "Calle 1", "1234", "ana@ejemplo.cl")
                )

                aplicacion.repositorio.registrarProducto(
                    Producto("Pizza", 12000.0, emptyMap())
                )
            }
        }

        elementoPedido("confirmar-pedido").assertIsNotEnabled()

        seleccionarPedido()

        elementoPedido("confirmar-pedido").assertIsEnabled()

        volver()
    }

    @Test
    fun consultaCatalogoDeProductos() {
        registroProducto()

        abrir("Productos")

        esperar("Catalogo de productos")

        compose.onNodeWithText(
            "#1 - Pizza Pepperoni"
        ).performScrollTo().assertIsDisplayed()

        volver()
    }



    @Test
    fun comparteRepositorioDeAplicacionConLaInterfaz() {
        registroCliente()

        compose.runOnIdle {
            runBlocking {
                assertEquals(
                    1,
                    aplicacion.repositorio.clientesRegistrados.value.size
                )

                aplicacion.repositorio.registrarCliente(
                    Cliente("Luis", "Calle 2", "123456", "luis@ejemplo.cl")
                )
            }
        }

        esperar("Clientes registrados: 2")

        compose.activityRule.scenario.recreate()

        esperar("Clientes registrados: 2")
    }

    @Test
    fun despliegaYOcultaHistorialDePedidos() {
        prepararCatalogos()
        abrir("Pedidos")
        seleccionarPedido()

        elementoPedido("confirmar-pedido").performClick()
        esperar("Pedido registrado.")

        elementoPedido("historial-1").performClick()
        esperar("Ocultar historial")

        compose.onNodeWithText(
            "Pedido registrado. Cliente #1.",
            substring = true
        ).assertExists()

        elementoPedido("historial-1").performClick()
        esperar("Ver historial")

        compose.onNodeWithText(
            "Pedido registrado. Cliente #1.",
            substring = true
        ).assertDoesNotExist()

        volver()
    }

    @Test
    fun actualizaYCancelaPedidos() {
        prepararCatalogos()
        abrir("Pedidos")
        seleccionarPedido()

        elementoPedido("confirmar-pedido").performClick()
        esperar("Pedido registrado.")

        elementoPedido("estado-1-EN_PREPARACION").performClick()

        esperar("Estado actualizado.")

        elementoPedido("cancelar-1").performClick()

        compose.onNodeWithText(
            "Confirmar cancelacion"
        ).performClick()

        esperar("Pedido cancelado.")

        compose.runOnIdle {
            assertEquals(
                EstadoPedido.CANCELADO,
                aplicacion.repositorio.pedidosRegistrados.value.single().estado
            )
        }

        volver()
    }

    @Test
    fun registraRepartidorYGestionaDespacho() {
        prepararCatalogos()

        compose.runOnIdle {
            runBlocking {
                aplicacion.repositorio.registrarPedido(1, listOf(1))

                aplicacion.repositorio.actualizarEstadoPedido(
                    1, EstadoPedido.EN_PREPARACION
                )
            }
        }

        abrir("Repartidores")

        escribir("Nombre del repartidor", "Luis Soto")
        escribir("Contacto", "12345678")
        pulsar("Registrar repartidor")

        esperar("Repartidor registrado.")

        compose.onNodeWithTag("despacho-1")
            .performScrollTo()
            .assertIsNotEnabled()

        compose.onNodeWithText("Asignar repartidor")
            .performScrollTo().performClick()

        compose.onNodeWithText("#1 - Luis Soto")
            .performClick()

        esperar("Repartidor asignado.")

        compose.onNodeWithTag("despacho-1")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        esperar("Despacho actualizado.")

        compose.runOnIdle {
            assertEquals(
                EstadoPedido.EN_CAMINO,
                aplicacion.repositorio.pedidosRegistrados.value.single().estado
            )
        }

        volver()
    }
}

@RunWith(AndroidJUnit4::class)
class ClientesRecreacionTest {

    @get:Rule(order = 0)
    val aislamiento = object : ExternalResource() {

        override fun before() {
            InstrumentationRegistry.getInstrumentation()
                .runOnMainSync {
                    ApplicationProvider.getApplicationContext<
                        PizzeriaApplicationPruebas>()
                        .reiniciarRepositorio()
                }
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ClientesActivity>()

    private fun esperarFormulario() {
        compose.waitUntil(10000) {
            try {
                compose.onAllNodes(
                    hasSetTextAction() and hasText("Nombre")
                ).fetchSemanticsNodes().isNotEmpty()
            } catch (error: IllegalStateException) {
                if (error.message?.startsWith(
                    "No compose hierarchies found"
                ) == true) {
                    false
                } else {
                    throw error
                }
            }
        }

        compose.waitForIdle()
    }

    @Test
    fun conservaFormularioAlRecrearActivity() {
        esperarFormulario()

        compose.onNode(
            hasSetTextAction() and hasText("Nombre")
        ).performScrollTo()
            .performTextReplacement("Carlos Soto")

        Espresso.closeSoftKeyboard()

        compose.onNode(
            hasSetTextAction() and hasText("Nombre")
        ).assertTextContains("Carlos Soto")

        compose.activityRule.scenario.recreate()

        esperarFormulario()

        compose.onNode(
            hasSetTextAction() and hasText("Nombre")
        ).assertTextContains("Carlos Soto")
    }
}
