package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CancellationException
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.repository.RegistroRepositorio
import com.example.pizzeriaapp.repository.ProductoRepositorio
import com.example.pizzeriaapp.repository.PedidoRepositorio

data class EstadoSeleccionPedido(
    val clienteId: Int? = null,
    val productoIds: List<Int> = emptyList(),
    val notas: String = ""
)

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

    private val _seleccionPedido = MutableLiveData(
        EstadoSeleccionPedido(
            clienteId = estadoGuardado["pedidoClienteId"],
            productoIds = estadoGuardado
                .get<IntArray>("pedidoProductoIds")
                ?.toList().orEmpty(),
            notas = estadoGuardado["pedidoNotas"] ?: ""
        )
    )

    val seleccionPedido: LiveData<EstadoSeleccionPedido> =
        _seleccionPedido

    private val _mensajePedido = MutableLiveData<String?>(null)

    val mensajePedido: LiveData<String?> = _mensajePedido

    private fun estado() = requireNotNull(_seleccionPedido.value)

    private fun actualizarSeleccion(valor: EstadoSeleccionPedido) {
        estadoGuardado["pedidoClienteId"] = valor.clienteId
        estadoGuardado["pedidoProductoIds"] =
            valor.productoIds.toIntArray()
        estadoGuardado["pedidoNotas"] = valor.notas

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
        val productos = estado().productoIds.toMutableList()

        if (productos.remove(id)) {
            actualizarSeleccion(
                estado().copy(productoIds = productos.toList())
            )
        }
    }

    fun cambiarNotas(valor: String) {
        actualizarSeleccion(estado().copy(notas = valor))
    }

    fun registrarPedido() = ejecutar {
        val seleccion = estado()

        val error = validarSeleccionPedido(
            seleccion,
            clientesRegistrados.value,
            productosRegistrados.value
        )

        if (error != null) {
            _mensajePedido.value = error
            return@ejecutar
        }

        try {
            pedidoRepositorio.registrarPedido(
                clienteId = requireNotNull(seleccion.clienteId),
                productoIds = seleccion.productoIds,
                notas = seleccion.notas
            )

            actualizarSeleccion(EstadoSeleccionPedido())
            _mensajePedido.value = "Pedido registrado."

        } catch (error: CancellationException) {
            throw error
        } catch (error: IllegalArgumentException) {
            _mensajePedido.value =
                error.message ?: "Seleccion de pedido invalida."

        } catch (error: IllegalStateException) {
            _mensajePedido.value =
                error.message ?: "No se pudo completar la operacion."

        } catch (error: Exception) {
            _mensajePedido.value =
                "No se pudo completar la operacion."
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

    fun limpiarMensajePedido() {
        _mensajePedido.value = null
    }
}
