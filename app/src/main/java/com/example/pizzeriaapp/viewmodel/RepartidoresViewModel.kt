package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CancellationException
import com.example.pizzeriaapp.model.Repartidor
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.repository.RepartidorRepositorio
import com.example.pizzeriaapp.repository.PedidoRepositorio

data class EstadoRepartidor(
    val nombre: String = "",
    val contacto: String = "",
    val mensaje: String? = null
)

class RepartidoresViewModel(
    private val repositorio: RepartidorRepositorio,
    private val pedidos: PedidoRepositorio,
    private val guardado: SavedStateHandle
) : OperacionViewModel() {

    val repartidoresRegistrados = repositorio.repartidoresRegistrados
    val pedidosRegistrados = pedidos.pedidosRegistrados

    private val _estado = MutableLiveData(
        EstadoRepartidor(
            nombre = guardado["nombre"] ?: "",
            contacto = guardado["contacto"] ?: ""
        )
    )

    val estado: LiveData<EstadoRepartidor> = _estado

    private fun actual() = requireNotNull(_estado.value)

    private fun actualizar(valor: EstadoRepartidor) {
        guardado["nombre"] = valor.nombre
        guardado["contacto"] = valor.contacto
        _estado.value = valor
    }

    fun cambiarNombre(valor: String) {
        actualizar(actual().copy(nombre = valor))
    }

    fun cambiarContacto(valor: String) {
        actualizar(actual().copy(contacto = valor))
    }

    fun registrarRepartidor() = ejecutar {
        try {
            repositorio.registrarRepartidor(
                Repartidor(
                    actual().nombre.trim(),
                    actual().contacto.trim()
                )
            )

            actualizar(
                EstadoRepartidor(mensaje = "Repartidor registrado.")
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            actualizar(actual().copy(
                mensaje = error.message ?: "No se pudo registrar."
            ))
        }
    }

    fun actualizarDespacho(id: Int, destino: EstadoPedido) = ejecutar {
        try {
            require(
                destino == EstadoPedido.EN_CAMINO ||
                    destino == EstadoPedido.ENTREGADO
            ) {
                "Estado de despacho invalido."
            }

            pedidos.actualizarEstadoPedido(id, destino)

            actualizar(actual().copy(
                mensaje = "Despacho actualizado."
            ))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            actualizar(actual().copy(
                mensaje = error.message ?: "No se pudo actualizar."
            ))
        }
    }
}
