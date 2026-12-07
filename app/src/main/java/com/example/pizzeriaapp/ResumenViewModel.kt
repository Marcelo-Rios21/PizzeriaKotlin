package com.example.pizzeriaapp

import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResumenViewModel : ViewModel() {

    private val registro = PizzeriaRepositorioLocal()

    private val _resumen = MutableLiveData(
        ResumenPizzeria(0, 0, null)
    )
    val resumen: LiveData<ResumenPizzeria> = _resumen

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val _progreso = MutableLiveData<String?>(null)
    val progreso: LiveData<String?> = _progreso

    init {
        ejecutarConProgreso("Cargando datos...") {
            null
        }
    }

    fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String
    ): Boolean {

        if (_progreso.value != null) {
            return false
        }

        if (listOf(nombre, direccion, telefono, correo).any { it.isBlank() }) {
            _mensaje.value = "Completa todos los datos del cliente."
            return false
        }

        registro.registrarCliente(
            Cliente(
                nombre.trim(),
                direccion.trim(),
                telefono.trim(),
                correo.trim()
            )
        )

        actualizarResumen("Cliente registrado.")
        return true
    }

    fun registrarProducto(
        nombre: String,
        precioTexto: String
    ): Boolean {

        if (_progreso.value != null) {
            return false
        }

        if (nombre.isBlank()) {
            _mensaje.value = "Ingresa el nombre del producto."
            return false
        }

        val precio = precioTexto.trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (precio == null) {
            _mensaje.value = "Ingresa un precio numerico valido."
            return false
        }

        return try {
            registro.registrarProducto(
                Producto(
                    nombre = nombre.trim(),
                    precio = precio,
                    ingredientes = emptyMap()
                )
            )

            actualizarResumen("Producto registrado.")
            true

        } catch (error: IllegalArgumentException) {
            _mensaje.value = error.message
            false
        }
    }

    fun registrarPedido() {
        ejecutarConProgreso("Generando pedido...") {
            registro.registrarPedido()
            "Pedido registrado."
        }
    }

    private fun ejecutarConProgreso(
        textoProgreso: String,
        operacion: () -> String?
    ) {
        if (_progreso.value != null) {
            return
        }

        _progreso.value = textoProgreso
        _mensaje.value = null

        viewModelScope.launch {
            val inicio = SystemClock.elapsedRealtime()

            try {
                val resultado = withContext(Dispatchers.Default) {
                    val mensajeOperacion = try {
                        operacion()
                    } catch (error: IllegalStateException) {
                        error.message ?: "No se pudo completar la operación."
                    }

                    registro.resumen.value to mensajeOperacion
                }

                // Duracion visual minima del indicador.
                val transcurrido =
                    SystemClock.elapsedRealtime() - inicio

                val restante =
                    TIEMPO_MINIMO_PROGRESO - transcurrido

                if (restante > 0) {
                    delay(restante)
                }

                _resumen.value = resultado.first
                _mensaje.value = resultado.second

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {
                Log.e(
                    "ResumenViewModel",
                    "Error al procesar los datos",
                    error
                )

                _mensaje.value = "No se pudo completar la operación."

            } finally {
                _progreso.value = null
            }
        }
    }

    private fun actualizarResumen(texto: String) {
        _resumen.value = registro.resumen.value
        _mensaje.value = texto
    }

    private companion object {
        const val TIEMPO_MINIMO_PROGRESO = 800L
    }
}
