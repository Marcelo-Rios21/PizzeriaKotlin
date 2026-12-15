package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.model.ResumenPizzeria
import org.junit.Assert.assertEquals
import org.junit.Test

class MainViewModelTest : EntornoViewModelTest() {

    @Test
    fun obtieneResumenInmediatamente() {
        val repositorio = RepositorioPruebas()
        val esperado = ResumenPizzeria(2, 1, "Ana Perez")

        repositorio.publicarResumen(esperado)

        val vm = MainViewModel(repositorio)

        assertEquals(esperado, vm.resumen.value)
    }

    @Test
    fun actualizaResumenCuandoRepositorioPublicaCambios() {
        val repositorio = RepositorioPruebas()
        val vm = MainViewModel(repositorio)

        val primero = ResumenPizzeria(1, 0, "Ana")
        val segundo = ResumenPizzeria(1, 2, "Ana")

        repositorio.publicarResumen(primero)
        assertEquals(primero, vm.resumen.value)

        repositorio.publicarResumen(segundo)
        assertEquals(segundo, vm.resumen.value)
    }

    @Test
    fun comienzaConResumenVacio() {
        val vm = MainViewModel(RepositorioPruebas())

        assertEquals(
            ResumenPizzeria(0, 0, null),
            vm.resumen.value
        )
    }
}
