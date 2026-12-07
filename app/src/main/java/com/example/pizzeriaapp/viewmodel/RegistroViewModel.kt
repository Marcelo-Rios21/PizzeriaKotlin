package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.repository.RegistroRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EstadoCliente(
    val nombre: String = "",
    val direccion: String = "",
    val telefono: String = "",
    val correo: String = "",
    val mensaje: String? = null
)

class RegistroViewModel(
    private val repositorio: RegistroRepositorio,
    private val procesamiento: ProcesamientoPizzeria,
    private val estadoGuardado: SavedStateHandle,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _cliente = MutableLiveData(
        EstadoCliente(
            nombre = estadoGuardado["nombre"] ?: "",
            direccion = estadoGuardado["direccion"] ?: "",
            telefono = estadoGuardado["telefono"] ?: "",
            correo = estadoGuardado["correo"] ?: ""
        )
    )

    val cliente: LiveData<EstadoCliente> = _cliente

    private val _mensajePedido = MutableLiveData<String?>(null)

    val mensajePedido: LiveData<String?> = _mensajePedido

    private var versionMensajePedido = 0L

    private fun estadoCliente(): EstadoCliente =
        requireNotNull(_cliente.value)

    private fun actualizarCliente(estado: EstadoCliente) {
        estadoGuardado["nombre"] = estado.nombre
        estadoGuardado["direccion"] = estado.direccion
        estadoGuardado["telefono"] = estado.telefono
        estadoGuardado["correo"] = estado.correo

        _cliente.value = estado
    }

    fun cambiarNombre(valor: String) {
        actualizarCliente(
            estadoCliente().copy(nombre = valor)
        )
    }

    fun cambiarDireccion(valor: String) {
        actualizarCliente(
            estadoCliente().copy(direccion = valor)
        )
    }

    fun cambiarTelefono(valor: String) {
        actualizarCliente(
            estadoCliente().copy(telefono = valor)
        )
    }

    fun cambiarCorreo(valor: String) {
        actualizarCliente(
            estadoCliente().copy(correo = valor)
        )
    }

    fun registrarCliente() {
        if (procesamiento.ocupado) {
            return
        }

        val estado = estadoCliente()

        try {
            val cliente = Cliente(
                nombre = estado.nombre.trim(),
                direccion = estado.direccion.trim(),
                telefono = estado.telefono.trim(),
                correo = estado.correo.trim()
            )

            repositorio.registrarCliente(cliente)

            actualizarCliente(
                EstadoCliente(
                    mensaje = "Cliente registrado."
                )
            )
        } catch (error: IllegalArgumentException) {
            actualizarCliente(
                estado.copy(
                    mensaje = error.message
                        ?: "Datos del cliente invalidos."
                )
            )
        } catch (error: Exception) {
            actualizarCliente(
                estado.copy(
                    mensaje = "No se pudo registrar el cliente."
                )
            )
        }
    }

    fun registrarPedido() {
        if (!procesamiento.iniciar("Generando pedido...")) {
            return
        }

        _mensajePedido.value = null

        val version = versionMensajePedido

        viewModelScope.launch {

            try {
                procesamiento.conDuracionMinima {
                    withContext(dispatcher) {
                        repositorio.registrarPedido()
                    }
                }

                publicarMensajePedido(
                    version,
                    "Pedido registrado."
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalStateException) {
                publicarMensajePedido(
                    version,
                    error.message
                        ?: "No se pudo completar la operacion."
                )
            } catch (error: Exception) {
                publicarMensajePedido(
                    version,
                    "No se pudo completar la operacion."
                )
            } finally {
                procesamiento.finalizar()
            }
        }
    }

    private fun publicarMensajePedido(
        version: Long,
        mensaje: String
    ) {
        if (version == versionMensajePedido) {
            _mensajePedido.value = mensaje
        }
    }

    fun limpiarMensajeCliente() {
        actualizarCliente(
            estadoCliente().copy(mensaje = null)
        )
    }

    fun limpiarMensajePedido() {
        versionMensajePedido++
        _mensajePedido.value = null
    }
}
