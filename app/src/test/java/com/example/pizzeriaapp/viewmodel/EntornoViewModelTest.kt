package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import com.example.pizzeriaapp.repository.ProductoRepositorio
import com.example.pizzeriaapp.repository.RegistroRepositorio
import com.example.pizzeriaapp.repository.ResumenRepositorio
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule

@OptIn(ExperimentalCoroutinesApi::class)
abstract class EntornoViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    protected val dispatcher = StandardTestDispatcher()

    private val viewModels = mutableListOf<ViewModel>()

    @Before
    fun prepararEntorno() {
        Dispatchers.setMain(dispatcher)
    }

    protected fun <T : ViewModel> controlar(
        viewModel: T
    ): T {
        viewModels.add(viewModel)
        return viewModel
    }

    @After
    fun liberarEntorno() {
        try {
            viewModels.forEach {
                it.viewModelScope.cancel()
            }

            dispatcher.scheduler.runCurrent()
        } finally {
            viewModels.clear()
            Dispatchers.resetMain()
        }
    }
}

internal class RepositorioPruebas :
    ResumenRepositorio,
    RegistroRepositorio,
    ProductoRepositorio {

    private val estadoResumen = MutableStateFlow(
        ResumenPizzeria(0, 0, null)
    )

    override val resumen: StateFlow<ResumenPizzeria> =
        estadoResumen

    val clientes = mutableListOf<Cliente>()

    val productos = mutableListOf<Producto>()

    var solicitudesPedido = 0
        private set

    var errorPedido: Exception? = null

    fun publicarResumen(valor: ResumenPizzeria) {
        estadoResumen.value = valor
    }

    override fun registrarCliente(cliente: Cliente) {
        clientes.add(cliente)
    }

    override fun registrarProducto(producto: Producto) {
        productos.add(producto)
    }

    override fun registrarPedido(fecha: LocalDate): Pedido {
        solicitudesPedido++

        errorPedido?.let { throw it }

        return Pedido(
            id = solicitudesPedido,
            cliente = Cliente(
                "Cliente de prueba",
                "Direccion de prueba",
                "123456789",
                "prueba@ejemplo.cl"
            ),
            productos = listOf(
                Producto(
                    nombre = "Pizza de prueba",
                    precio = 12000.0,
                    ingredientes = emptyMap()
                )
            ),
            fecha = LocalDate.of(2026, 11, 14)
        )
    }
}
