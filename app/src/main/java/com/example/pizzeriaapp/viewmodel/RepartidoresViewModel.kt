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
    val mensaje: String? = null,
    val idEdicion: Int? = null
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
            contacto = guardado["contacto"] ?: "",
            idEdicion = guardado["idEdicion"]
        )
    )

    val estado: LiveData<EstadoRepartidor> = _estado

    private fun actual() = requireNotNull(_estado.value)

    private fun actualizar(valor: EstadoRepartidor) {
        guardado["nombre"] = valor.nombre
        guardado["contacto"] = valor.contacto
        guardado["idEdicion"] = valor.idEdicion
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
            val datos = actual()

            val repartidor = Repartidor(
                datos.nombre.trim(),
                datos.contacto.trim(),
                datos.idEdicion ?: 0
            )

            if (datos.idEdicion == null) {
                repositorio.registrarRepartidor(repartidor)
            } else {
                repositorio.actualizarRepartidor(repartidor)
            }

            actualizar(EstadoRepartidor(
                mensaje = if (datos.idEdicion == null)
                    "Repartidor registrado."
                else "Repartidor actualizado."
            ))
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

    fun editarRepartidor(repartidor: Repartidor) {
        if (ocupado.value) return

        actualizar(EstadoRepartidor(
            nombre = repartidor.nombre,
            contacto = repartidor.contacto,
            idEdicion = repartidor.posicion
        ))
    }

    fun cancelarEdicion() {
        actualizar(EstadoRepartidor())
    }

    fun eliminarRepartidor(id: Int) = ejecutar {
        try {
            repositorio.eliminarRepartidor(id)

            val datos = actual()

            actualizar(
                if (datos.idEdicion == id)
                    EstadoRepartidor(mensaje = "Repartidor eliminado.")
                else datos.copy(mensaje = "Repartidor eliminado.")
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            actualizar(actual().copy(
                mensaje = "No se pudo eliminar el repartidor."
            ))
        }
    }

    fun asignarRepartidor(
        pedidoId: Int,
        repartidorId: Int
    ) = ejecutar {
        try {
            pedidos.asignarRepartidor(pedidoId, repartidorId)

            actualizar(actual().copy(
                mensaje = "Repartidor asignado."
            ))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            actualizar(actual().copy(
                mensaje = error.message ?: "No se pudo asignar el repartidor."
            ))
        }
    }
}
