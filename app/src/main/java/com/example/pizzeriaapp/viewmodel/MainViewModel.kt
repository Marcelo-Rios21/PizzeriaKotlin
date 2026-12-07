package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.model.ResumenPizzeria
import com.example.pizzeriaapp.repository.ResumenRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(
    private val repositorio: ResumenRepositorio,
    private val procesamiento: ProcesamientoPizzeria,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _resumen = MutableLiveData(
        ResumenPizzeria(0, 0, null)
    )

    val resumen: LiveData<ResumenPizzeria> = _resumen

    private val _mensaje = MutableLiveData<String?>(null)

    val mensaje: LiveData<String?> = _mensaje

    val progreso: LiveData<String?> = procesamiento.progreso

    private var versionMensaje = 0L

    init {
        cargarResumen()
    }

    private fun cargarResumen() {
        val version = versionMensaje
        val mostrarProgreso = procesamiento.iniciar(
            "Cargando datos..."
        )

        viewModelScope.launch {

            try {
                if (mostrarProgreso) {
                    val inicial = procesamiento.conDuracionMinima {
                        withContext(dispatcher) {
                            repositorio.resumen.value
                        }
                    }

                    _resumen.value = inicial
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (version == versionMensaje) {
                    _mensaje.value = "No se pudieron cargar los datos."
                }
            } finally {
                if (mostrarProgreso) {
                    procesamiento.finalizar()
                }
            }

            repositorio.resumen.collect { actual ->
                _resumen.value = actual
            }
        }
    }

    fun limpiarMensaje() {
        versionMensaje++
        _mensaje.value = null
    }
}
