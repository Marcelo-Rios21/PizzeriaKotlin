package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.repository.ProductoRepositorio

data class EstadoProducto(
    val nombre: String = "",
    val precio: String = "",
    val mensaje: String? = null
)

class ConsultaViewModel(
    private val repositorio: ProductoRepositorio,
    private val procesamiento: ProcesamientoPizzeria,
    private val estadoGuardado: SavedStateHandle
) : ViewModel() {

    private val _producto = MutableLiveData(
        EstadoProducto(
            nombre = estadoGuardado["nombre"] ?: "",
            precio = estadoGuardado["precio"] ?: ""
        )
    )

    val producto: LiveData<EstadoProducto> = _producto

    private fun estadoProducto(): EstadoProducto =
        requireNotNull(_producto.value)

    private fun actualizarProducto(estado: EstadoProducto) {
        estadoGuardado["nombre"] = estado.nombre
        estadoGuardado["precio"] = estado.precio

        _producto.value = estado
    }

    fun cambiarNombre(valor: String) {
        actualizarProducto(
            estadoProducto().copy(nombre = valor)
        )
    }

    fun cambiarPrecio(valor: String) {
        actualizarProducto(
            estadoProducto().copy(precio = valor)
        )
    }

    fun registrarProducto() {
        if (procesamiento.ocupado) {
            return
        }

        val estado = estadoProducto()

        if (estado.nombre.isBlank()) {
            actualizarProducto(
                estado.copy(
                    mensaje = "Ingresa el nombre del producto."
                )
            )
            return
        }

        val precio = estado.precio.trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (precio == null) {
            actualizarProducto(
                estado.copy(
                    mensaje = "Ingresa un precio numerico valido."
                )
            )
            return
        }

        try {
            val producto = Producto(
                nombre = estado.nombre.trim(),
                precio = precio,
                ingredientes = emptyMap()
            )

            repositorio.registrarProducto(producto)

            actualizarProducto(
                EstadoProducto(
                    mensaje = "Producto registrado."
                )
            )
        } catch (error: IllegalArgumentException) {
            actualizarProducto(
                estado.copy(
                    mensaje = error.message
                        ?: "Datos del producto invalidos."
                )
            )
        } catch (error: Exception) {
            actualizarProducto(
                estado.copy(
                    mensaje = "No se pudo registrar el producto."
                )
            )
        }
    }

    fun limpiarMensaje() {
        actualizarProducto(
            estadoProducto().copy(mensaje = null)
        )
    }
}
