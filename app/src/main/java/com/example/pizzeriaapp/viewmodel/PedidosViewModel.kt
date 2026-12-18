package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import kotlinx.coroutines.CancellationException

data class EstadoSeleccionPedido(
    val clienteId: Int? = null,
    val productoIds: List<Int> = emptyList(),
    val notas: String = "",
    val preferenciasEntrega: String = "",
    val entregaEstimada: String = "",
    val idEdicion: Int? = null
)

private val formatoEntrega =
    DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
        .withResolverStyle(ResolverStyle.STRICT)

fun entregaEnMillis(texto: String): Long? =
    if (texto.isBlank()) null
    else LocalDateTime.parse(texto.trim(), formatoEntrega)
        .atZone(ZoneId.systemDefault())
        .toInstant().toEpochMilli()

fun formatearEntrega(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(formatoEntrega)

fun validarSeleccionPedido(
    seleccion: EstadoSeleccionPedido,
    clientes: List<Cliente>,
    productos: List<Producto>
): String? = when {
    clientes.isEmpty() -> "Primero registra un cliente."
    productos.isEmpty() -> "Primero registra un producto."
    seleccion.clienteId == null -> "Selecciona un cliente."
    clientes.none { it.id == seleccion.clienteId } ->
        "El cliente seleccionado no existe."
    seleccion.productoIds.isEmpty() ->
        "Selecciona al menos un producto."
    seleccion.productoIds.any { id -> productos.none { it.id == id } } ->
        "La seleccion contiene productos inexistentes."
    runCatching { entregaEnMillis(seleccion.entregaEstimada) }.isFailure ->
        "Fecha de entrega invalida. Usa AAAA-MM-DD HH:mm."
    else -> null
}

class PedidosViewModel(
    repositorio: RegistroRepositorio,
    productoRepositorio: ProductoRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val estadoGuardado: SavedStateHandle
) : OperacionViewModel() {

    val clientesRegistrados = repositorio.clientesRegistrados
    val productosRegistrados = productoRepositorio.productosRegistrados
    val pedidosRegistrados = pedidoRepositorio.pedidosRegistrados
    val pedidosArchivados = pedidoRepositorio.pedidosArchivados

    private val _seleccionPedido = MutableLiveData(
        EstadoSeleccionPedido(
            clienteId = estadoGuardado["pedidoClienteId"],
            productoIds = estadoGuardado
                .get<IntArray>("pedidoProductoIds")
                ?.toList().orEmpty(),
            notas = estadoGuardado["pedidoNotas"] ?: "",
            preferenciasEntrega = estadoGuardado["pedidoPreferencias"] ?: "",
            entregaEstimada = estadoGuardado["pedidoEntrega"] ?: "",
            idEdicion = estadoGuardado["pedidoIdEdicion"]
        )
    )

    val seleccionPedido: LiveData<EstadoSeleccionPedido> =
        _seleccionPedido

    private val _mensajePedido = MutableLiveData<String?>(null)
    val mensajePedido: LiveData<String?> = _mensajePedido

    private fun estado() = requireNotNull(_seleccionPedido.value)

    private fun actualizarSeleccion(valor: EstadoSeleccionPedido) {
        estadoGuardado["pedidoClienteId"] = valor.clienteId
        estadoGuardado["pedidoProductoIds"] = valor.productoIds.toIntArray()
        estadoGuardado["pedidoNotas"] = valor.notas
        estadoGuardado["pedidoPreferencias"] = valor.preferenciasEntrega
        estadoGuardado["pedidoEntrega"] = valor.entregaEstimada
        estadoGuardado["pedidoIdEdicion"] = valor.idEdicion

        _seleccionPedido.value = valor
    }

    fun seleccionarCliente(id: Int) {
        actualizarSeleccion(estado().copy(clienteId = id))
    }

    fun agregarProducto(id: Int) {
        actualizarSeleccion(
            estado().copy(productoIds = estado().productoIds + id)
        )
    }

    fun quitarProducto(id: Int) {
        val ids = estado().productoIds.toMutableList()

        if (ids.remove(id)) {
            actualizarSeleccion(estado().copy(productoIds = ids.toList()))
        }
    }

    fun cambiarNotas(valor: String) {
        actualizarSeleccion(estado().copy(notas = valor))
    }

    fun cambiarPreferencias(valor: String) {
        actualizarSeleccion(estado().copy(preferenciasEntrega = valor))
    }

    fun cambiarEntrega(valor: String) {
        actualizarSeleccion(estado().copy(entregaEstimada = valor))
    }

    fun editarPedido(pedido: Pedido) {
        if (ocupado.value || pedido.eliminado ||
            pedido.estado != EstadoPedido.PENDIENTE) return

        actualizarSeleccion(EstadoSeleccionPedido(
            clienteId = pedido.cliente.id,
            productoIds = pedido.productos.map { it.id },
            notas = pedido.notas.orEmpty(),
            preferenciasEntrega = pedido.preferenciasEntrega.orEmpty(),
            entregaEstimada = pedido.entregaEstimadaMillis
                ?.let { formatearEntrega(it) }.orEmpty(),
            idEdicion = pedido.id
        ))
        _mensajePedido.value = null
    }

    fun cancelarEdicion() {
        actualizarSeleccion(EstadoSeleccionPedido())
        _mensajePedido.value = null
    }

    fun registrarPedido() = ejecutar {
        val seleccion = estado()

        val error = validarSeleccionPedido(
            seleccion, clientesRegistrados.value, productosRegistrados.value
        )

        if (error != null) {
            _mensajePedido.value = error
            return@ejecutar
        }

        try {
            val clienteId = requireNotNull(seleccion.clienteId)
            val entrega = entregaEnMillis(seleccion.entregaEstimada)

            if (seleccion.idEdicion == null) {
                pedidoRepositorio.registrarPedido(
                    clienteId = clienteId,
                    productoIds = seleccion.productoIds,
                    notas = seleccion.notas,
                    preferenciasEntrega = seleccion.preferenciasEntrega,
                    entregaEstimadaMillis = entrega
                )
            } else {
                pedidoRepositorio.editarPedido(
                    seleccion.idEdicion,
                    clienteId,
                    seleccion.productoIds,
                    seleccion.notas,
                    seleccion.preferenciasEntrega,
                    entrega
                )
            }

            actualizarSeleccion(EstadoSeleccionPedido())

            _mensajePedido.value =
                if (seleccion.idEdicion == null) "Pedido registrado."
                else "Pedido actualizado."

        } catch (error: CancellationException) {
            throw error
        } catch (error: IllegalArgumentException) {
            _mensajePedido.value =
                error.message ?: "Seleccion de pedido invalida."
        } catch (error: IllegalStateException) {
            _mensajePedido.value =
                error.message ?: "No se pudo completar la operacion."
        } catch (error: Exception) {
            _mensajePedido.value = "No se pudo completar la operacion."
        }
    }

    fun actualizarEstado(id: Int, nuevoEstado: EstadoPedido) = ejecutar {
        try {
            pedidoRepositorio.actualizarEstadoPedido(id, nuevoEstado)
            _mensajePedido.value = "Estado actualizado."
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _mensajePedido.value =
                error.message ?: "No se pudo actualizar el pedido."
        }
    }

    fun cancelarPedido(id: Int) = ejecutar {
        try {
            pedidoRepositorio.cancelarPedido(id)
            _mensajePedido.value = "Pedido cancelado."
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _mensajePedido.value =
                error.message ?: "No se pudo cancelar el pedido."
        }
    }

    fun eliminarPedido(id: Int) = ejecutar {
        try {
            pedidoRepositorio.eliminarPedido(id)

            if (estado().idEdicion == id) {
                actualizarSeleccion(EstadoSeleccionPedido())
            }

            _mensajePedido.value = "Pedido eliminado y archivado."
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _mensajePedido.value =
                error.message ?: "No se pudo eliminar el pedido."
        }
    }

    fun limpiarMensajePedido() {
        _mensajePedido.value = null
    }
}
