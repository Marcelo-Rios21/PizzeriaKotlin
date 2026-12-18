package com.example.pizzeriaapp.model

import com.example.pizzeriaapp.utilidades.validarPrecioNoNegativo

@Promocionable
class Producto(
    val nombre: String,
    val precio: Double,
    ingredientes: Map<String, Int>,
    val categoria: String = "pizza",
    val id: Int = 0,
    val tamano: String = "Sin especificar"
) {
    val ingredientes: Map<String, Int> =
        java.util.Collections.unmodifiableMap(ingredientes.toMap())

    init {
        require(categoria.isNotBlank()) {
            "Ingresa una categoria."
        }

        require(tamano.isNotBlank()) {
            "Ingresa el tamano del producto."
        }

        require(this.ingredientes.all {
            it.key.isNotBlank() && it.value > 0
        }) {
            "Los ingredientes deben tener nombre y cantidad positiva."
        }

        require(nombre.isNotBlank()) {
            "Ingresa el nombre del producto."
        }

        validarPrecioNoNegativo(precio)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Producto) return false

        return id == other.id &&
            nombre == other.nombre &&
            categoria == other.categoria &&
            precio.compareTo(other.precio) == 0 &&
            ingredientes == other.ingredientes &&
            tamano == other.tamano
    }

    override fun hashCode(): Int {
        var resultado = nombre.hashCode()
        resultado = 31 * resultado + categoria.hashCode()
        resultado = 31 * resultado + id
        resultado = 31 * resultado + precio.hashCode()
        resultado = 31 * resultado + ingredientes.hashCode()
        resultado = 31 * resultado + tamano.hashCode()
        return resultado
    }

    fun detallarProducto(): String {
        val detalleIngredientes = ingredientes.entries.joinToString(", ") {
            "${it.key}: ${it.value}"
        }

        return "$nombre - $precio CLP - Ingredientes: $detalleIngredientes"
    }

    fun conId(nuevoId: Int): Producto = Producto(
        nombre = nombre,
        precio = precio,
        ingredientes = ingredientes,
        categoria = categoria,
        id = nuevoId,
        tamano = tamano
    )
}
