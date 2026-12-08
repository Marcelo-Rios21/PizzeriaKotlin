package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.model.ResumenPizzeria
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
class MainViewModelTest : EntornoViewModelTest() {

    @Test
    fun cargaResumenYRespetaDuracionMinima() = runTest {
        val repositorio = RepositorioPruebas()
        val procesamiento = ProcesamientoPizzeria()

        val esperado = ResumenPizzeria(
            2, 1, "Ana Perez"
        )

        repositorio.publicarResumen(esperado)

        val viewModel = controlar(
            MainViewModel(
                repositorio,
                procesamiento,
                dispatcher
            )
        )

        assertEquals(
            "Cargando datos...",
            viewModel.progreso.value
        )

        runCurrent()
        advanceTimeBy(799)
        runCurrent()

        assertTrue(procesamiento.ocupado)

        assertEquals(
            ResumenPizzeria(0, 0, null),
            viewModel.resumen.value
        )

        advanceTimeBy(1)
        runCurrent()

        assertEquals(esperado, viewModel.resumen.value)
        assertFalse(procesamiento.ocupado)
        assertNull(viewModel.progreso.value)
    }

    @Test
    fun actualizaResumenCuandoRepositorioPublicaCambios() =
        runTest {

            val repositorio = RepositorioPruebas()

            val viewModel = controlar(
                MainViewModel(
                    repositorio,
                    ProcesamientoPizzeria(),
                    dispatcher
                )
            )

            runCurrent()
            advanceTimeBy(800)
            runCurrent()

            val primerEstado = ResumenPizzeria(
                1, 0, "Ana Perez"
            )

            repositorio.publicarResumen(primerEstado)
            runCurrent()

            assertEquals(
                primerEstado,
                viewModel.resumen.value
            )

            val segundoEstado = ResumenPizzeria(
                1, 2, "Ana Perez"
            )

            repositorio.publicarResumen(segundoEstado)
            runCurrent()

            assertEquals(
                segundoEstado,
                viewModel.resumen.value
            )
        }

    @Test
    fun noInterrumpeProcesamientoDeOtroViewModel() =
        runTest {

            val repositorio = RepositorioPruebas()
            val procesamiento = ProcesamientoPizzeria()

            assertTrue(
                procesamiento.iniciar("Operacion activa")
            )

            val viewModel = controlar(
                MainViewModel(
                    repositorio,
                    procesamiento,
                    dispatcher
                )
            )

            runCurrent()

            val esperado = ResumenPizzeria(
                1, 1, "Ana Perez"
            )

            repositorio.publicarResumen(esperado)
            runCurrent()

            assertEquals(
                esperado,
                viewModel.resumen.value
            )

            assertTrue(procesamiento.ocupado)

            assertEquals(
                "Operacion activa",
                viewModel.progreso.value
            )

            procesamiento.finalizar()
            assertNull(viewModel.progreso.value)
        }
}
