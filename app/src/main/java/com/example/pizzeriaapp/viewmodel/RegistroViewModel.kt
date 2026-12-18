package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CancellationException
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.repository.RegistroRepositorio

data class EstadoCliente(
    val nombre: String = "",
    val direccion: String = "",
    val telefono: String = "",
    val correo: String = "",
    val mensaje: String? = null,
    val preferenciasCompra: String = "",
    val idEdicion: Int? = null
)

class RegistroViewModel(
    private val repositorio: RegistroRepositorio,
    private val estadoGuardado: SavedStateHandle
) : OperacionViewModel() {

    private val _cliente = MutableLiveData(
        EstadoCliente(
            nombre = estadoGuardado["nombre"] ?: "",
            direccion = estadoGuardado["direccion"] ?: "",
            telefono = estadoGuardado["telefono"] ?: "",
            correo = estadoGuardado["correo"] ?: "",
            preferenciasCompra = estadoGuardado["preferenciasCompra"] ?: "",
            idEdicion = estadoGuardado["idEdicion"]
        )
    )

    val cliente: LiveData<EstadoCliente> = _cliente

    val clientesRegistrados = repositorio.clientesRegistrados

    private fun estadoCliente(): EstadoCliente =
        requireNotNull(_cliente.value)

    private fun actualizarCliente(estado: EstadoCliente) {
        estadoGuardado["nombre"] = estado.nombre
        estadoGuardado["direccion"] = estado.direccion
        estadoGuardado["telefono"] = estado.telefono
        estadoGuardado["correo"] = estado.correo
        estadoGuardado["preferenciasCompra"] = estado.preferenciasCompra
        estadoGuardado["idEdicion"] = estado.idEdicion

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

    fun registrarCliente() = ejecutar {
        val estado = estadoCliente()

        try {
            val cliente = Cliente(
                nombre = estado.nombre.trim(),
                direccion = estado.direccion.trim(),
                telefono = estado.telefono.trim(),
                correo = estado.correo.trim(),
                preferenciasCompra = estado.preferenciasCompra.trim(),
                id = estado.idEdicion ?: 0
            )

            if (estado.idEdicion == null) {
                repositorio.registrarCliente(cliente)
            } else {
                repositorio.actualizarCliente(cliente)
            }

            actualizarCliente(
                EstadoCliente(
                    mensaje = if (estado.idEdicion == null)
                        "Cliente registrado."
                    else "Cliente actualizado."
                )
            )
        } catch (error: CancellationException) {
            throw error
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

    fun limpiarMensajeCliente() {
        actualizarCliente(
            estadoCliente().copy(mensaje = null)
        )
    }

    fun cambiarPreferencias(valor: String) {
        actualizarCliente(estadoCliente().copy(
            preferenciasCompra = valor
        ))
    }

    fun editarCliente(cliente: Cliente) {
        if (ocupado.value) return
        actualizarCliente(EstadoCliente(
            nombre = cliente.nombre,
            direccion = cliente.direccion,
            telefono = cliente.telefono,
            correo = cliente.correo,
            preferenciasCompra = cliente.preferenciasCompra,
            idEdicion = cliente.id
        ))
    }

    fun cancelarEdicion() {
        actualizarCliente(EstadoCliente())
    }

    fun eliminarCliente(id: Int) = ejecutar {
        try {
            repositorio.eliminarCliente(id)

            val actual = estadoCliente()

            actualizarCliente(
                if (actual.idEdicion == id)
                    EstadoCliente(mensaje = "Cliente eliminado.")
                else actual.copy(mensaje = "Cliente eliminado.")
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            actualizarCliente(estadoCliente().copy(
                mensaje = "No se pudo eliminar el cliente."
            ))
        }
    }
}
