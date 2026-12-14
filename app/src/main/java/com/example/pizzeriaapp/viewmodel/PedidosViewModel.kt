package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.repository.RegistroRepositorio
import com.example.pizzeriaapp.repository.ProductoRepositorio
import com.example.pizzeriaapp.repository.PedidoRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EstadoSeleccionPedido(
    val clienteId: Int? = null,
    val productoIds: List<Int> = emptyList(),
    val notas: String = ""
)

class PedidosViewModel(
    private val repositorio: RegistroRepositorio,
    private val productoRepositorio: ProductoRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val procesamiento: ProcesamientoPizzeria,
    private val estadoGuardado: SavedStateHandle,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    val clientesRegistrados = repositorio.clientesRegistrados

    val productosRegistrados =
        productoRepositorio.productosRegistrados

    private val _seleccionPedido = MutableLiveData(
        EstadoSeleccionPedido(
            clienteId = estadoGuardado["pedidoClienteId"],
            productoIds = estadoGuardado
                .get<IntArray>("pedidoProductoIds")
                ?.toList()
                .orEmpty(),
            notas = estadoGuardado["pedidoNotas"] ?: ""
        )
    )

    val seleccionPedido: LiveData<EstadoSeleccionPedido> =
        _seleccionPedido

    private fun estadoPedido(): EstadoSeleccionPedido =
        requireNotNull(_seleccionPedido.value)

    private fun actualizarSeleccion(
        estado: EstadoSeleccionPedido
    ) {
        estadoGuardado["pedidoClienteId"] = estado.clienteId
        estadoGuardado["pedidoProductoIds"] =
            estado.productoIds.toIntArray()
        estadoGuardado["pedidoNotas"] = estado.notas

        _seleccionPedido.value = estado
    }

    fun seleccionarCliente(id: Int) {
        if (procesamiento.ocupado) return

        actualizarSeleccion(
            estadoPedido().copy(clienteId = id)
        )
    }

    fun agregarProducto(id: Int) {
        if (procesamiento.ocupado) return

        val estado = estadoPedido()

        actualizarSeleccion(
            estado.copy(
                productoIds = estado.productoIds + id
            )
        )
    }

    fun quitarProducto(id: Int) {
        if (procesamiento.ocupado) return

        val estado = estadoPedido()
        val productos = estado.productoIds.toMutableList()

        if (productos.remove(id)) {
            actualizarSeleccion(
                estado.copy(productoIds = productos.toList())
            )
        }
    }

    fun cambiarNotas(valor: String) {
        if (procesamiento.ocupado) return

        actualizarSeleccion(
            estadoPedido().copy(notas = valor)
        )
    }

    private val _mensajePedido = MutableLiveData<String?>(null)

    val mensajePedido: LiveData<String?> = _mensajePedido

    private var versionMensajePedido = 0L

    fun registrarPedido() {
        if (procesamiento.ocupado) return

        val seleccion = estadoPedido()
        val clienteId = seleccion.clienteId

        if (clientesRegistrados.value.isEmpty()) {
            _mensajePedido.value = "Primero registra un cliente."
            return
        }

        if (productosRegistrados.value.isEmpty()) {
            _mensajePedido.value = "Primero registra un producto."
            return
        }

        if (clienteId == null) {
            _mensajePedido.value = "Selecciona un cliente."
            return
        }

        if (seleccion.productoIds.isEmpty()) {
            _mensajePedido.value = "Selecciona al menos un producto."
            return
        }

        if (!procesamiento.iniciar("Generando pedido...")) {
            return
        }

        _mensajePedido.value = null

        val version = versionMensajePedido

        viewModelScope.launch {

            try {
                procesamiento.conDuracionMinima {
                    withContext(dispatcher) {
                        pedidoRepositorio.registrarPedido(
                            clienteId = clienteId,
                            productoIds = seleccion.productoIds,
                            notas = seleccion.notas
                        )
                    }
                }

                actualizarSeleccion(EstadoSeleccionPedido())

                publicarMensajePedido(
                    version,
                    "Pedido registrado."
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalArgumentException) {
                publicarMensajePedido(
                    version,
                    error.message ?: "Seleccion de pedido invalida."
                )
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

    fun limpiarMensajePedido() {
        versionMensajePedido++
        _mensajePedido.value = null
    }
}
