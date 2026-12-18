package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CancellationException
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.repository.ProductoRepositorio

data class EstadoProducto(
    val nombre: String = "",
    val precio: String = "",
    val mensaje: String? = null,
    val categoria: String = "pizza",
    val tamano: String = "Mediana",
    val ingredientes: String = "",
    val idEdicion: Int? = null
)

class ConsultaViewModel(
    private val repositorio: ProductoRepositorio,
    private val estadoGuardado: SavedStateHandle
) : OperacionViewModel() {

    private val _producto = MutableLiveData(
        EstadoProducto(
            nombre = estadoGuardado["nombre"] ?: "",
            precio = estadoGuardado["precio"] ?: "",
            categoria = estadoGuardado["categoria"] ?: "pizza",
            tamano = estadoGuardado["tamano"] ?: "Mediana",
            ingredientes = estadoGuardado["ingredientes"] ?: "",
            idEdicion = estadoGuardado["idEdicion"]
        )
    )

    val producto: LiveData<EstadoProducto> = _producto

    val productosRegistrados = repositorio.productosRegistrados

    private fun estadoProducto(): EstadoProducto =
        requireNotNull(_producto.value)

    private fun actualizarProducto(estado: EstadoProducto) {
        estadoGuardado["nombre"] = estado.nombre
        estadoGuardado["precio"] = estado.precio
        estadoGuardado["categoria"] = estado.categoria
        estadoGuardado["tamano"] = estado.tamano
        estadoGuardado["ingredientes"] = estado.ingredientes
        estadoGuardado["idEdicion"] = estado.idEdicion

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

    fun registrarProducto() = ejecutar {
        val estado = estadoProducto()

        if (estado.nombre.isBlank()) {
            actualizarProducto(
                estado.copy(
                    mensaje = "Ingresa el nombre del producto."
                )
            )
            return@ejecutar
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
            return@ejecutar
        }

        try {
            val producto = Producto(
                nombre = estado.nombre.trim(),
                precio = precio,
                ingredientes = interpretarIngredientes(estado.ingredientes),
                categoria = estado.categoria.trim(),
                tamano = estado.tamano.trim(),
                id = estado.idEdicion ?: 0
            )

            if (estado.idEdicion == null) {
                repositorio.registrarProducto(producto)
            } else {
                repositorio.actualizarProducto(producto)
            }

            actualizarProducto(
                EstadoProducto(
                    mensaje = if (estado.idEdicion == null)
                        "Producto registrado."
                    else "Producto actualizado."
                )
            )
        } catch (error: CancellationException) {
            throw error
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

    fun cambiarCategoria(valor: String) {
        actualizarProducto(estadoProducto().copy(categoria = valor))
    }

    fun cambiarTamano(valor: String) {
        actualizarProducto(estadoProducto().copy(tamano = valor))
    }

    fun cambiarIngredientes(valor: String) {
        actualizarProducto(estadoProducto().copy(ingredientes = valor))
    }

    private fun interpretarIngredientes(
        texto: String
    ): Map<String, Int> {
        if (texto.isBlank()) return emptyMap()

        val ingredientes = texto.split(",").map { elemento ->
            val partes = elemento.split(":", limit = 2)

            require(partes.size == 2 && partes[0].isNotBlank()) {
                "Formato de ingredientes: Queso:2, Tomate:1."
            }

            val cantidad = partes[1].trim().toIntOrNull()

            require(cantidad != null && cantidad > 0) {
                "La cantidad de cada ingrediente debe ser positiva."
            }

            partes[0].trim() to cantidad
        }

        require(ingredientes.map {
            it.first.lowercase()
        }.distinct().size == ingredientes.size) {
            "No repitas ingredientes."
        }

        return ingredientes.toMap()
    }

    fun editarProducto(producto: Producto) {
        if (ocupado.value) return

        actualizarProducto(EstadoProducto(
            nombre = producto.nombre,
            precio = producto.precio.toString(),
            categoria = producto.categoria,
            tamano = producto.tamano,
            ingredientes = producto.ingredientes.entries
                .joinToString(", ") { "${it.key}:${it.value}" },
            idEdicion = producto.id
        ))
    }

    fun cancelarEdicion() {
        actualizarProducto(EstadoProducto())
    }

    fun eliminarProducto(id: Int) = ejecutar {
        try {
            repositorio.eliminarProducto(id)

            val actual = estadoProducto()

            actualizarProducto(
                if (actual.idEdicion == id)
                    EstadoProducto(mensaje = "Producto eliminado.")
                else actual.copy(mensaje = "Producto eliminado.")
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            actualizarProducto(estadoProducto().copy(
                mensaje = "No se pudo eliminar el producto."
            ))
        }
    }
}
