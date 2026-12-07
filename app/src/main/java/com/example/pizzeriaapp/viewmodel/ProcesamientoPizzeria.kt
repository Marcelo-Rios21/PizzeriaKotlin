package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

class ProcesamientoPizzeria {

    private val _progreso = MutableLiveData<String?>(null)

    val progreso: LiveData<String?> = _progreso

    val ocupado: Boolean
        get() = _progreso.value != null

    fun iniciar(mensaje: String): Boolean {
        if (ocupado) {
            return false
        }

        _progreso.value = mensaje
        return true
    }

    fun finalizar() {
        _progreso.value = null
    }

    suspend fun <T> conDuracionMinima(
        operacion: suspend () -> T
    ): T = coroutineScope {

        val espera = async(
            start = CoroutineStart.UNDISPATCHED
        ) {
            delay(TIEMPO_MINIMO_PROGRESO)
        }

        try {
            operacion()
        } finally {
            espera.await()
        }
    }

    private companion object {
        const val TIEMPO_MINIMO_PROGRESO = 800L
    }
}
