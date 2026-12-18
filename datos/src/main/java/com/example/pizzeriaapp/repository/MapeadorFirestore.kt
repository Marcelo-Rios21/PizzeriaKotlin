package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.*
import java.time.LocalDate

internal object MapeadorFirestore {

    private fun mapa(valor: Any?): Map<String, Any?> {
        val origen = requireNotNull(valor as? Map<*, *>) {
            "Documento invalido."
        }

        return origen.entries.associate { (clave, contenido) ->
            require(clave is String) {
                "Clave de documento invalida."
            }

            clave to contenido
        }
    }

    private fun Map<String, Any?>.texto(
        campo: String
    ): String = requireNotNull(this[campo] as? String) {
        "Campo invalido: $campo."
    }

    private fun Map<String, Any?>.entero(
        campo: String
    ): Int {
        val numero = requireNotNull(
            this[campo] as? Number
        ).toLong()

        require(numero in 1L..Int.MAX_VALUE.toLong())

        return numero.toInt()
    }

    fun cliente(
        cliente: Cliente,
        id: Int = cliente.id
    ): Map<String, Any?> = mapOf(
        "id" to id,
        "nombre" to cliente.nombre,
        "direccion" to cliente.direccion,
        "telefono" to cliente.telefono,
        "correo" to cliente.correo
    )

    fun cliente(datos: Map<String, Any?>): Cliente =
        Cliente(
            nombre = datos.texto("nombre"),
            direccion = datos.texto("direccion"),
            telefono = datos.texto("telefono"),
            correo = datos.texto("correo"),
            id = datos.entero("id")
        )

    fun producto(
        producto: Producto,
        id: Int = producto.id
    ): Map<String, Any?> = mapOf(
        "id" to id,
        "nombre" to producto.nombre,
        "precio" to producto.precio,
        "ingredientes" to producto.ingredientes,
        "categoria" to producto.categoria
    )

    fun producto(datos: Map<String, Any?>): Producto =
        Producto(
            nombre = datos.texto("nombre"),
            precio = requireNotNull(
                datos["precio"] as? Number
            ).toDouble(),
            ingredientes = mapa(
                datos["ingredientes"] ?: emptyMap<String, Int>()
            ).mapValues {
                requireNotNull(it.value as? Number).toInt()
            },
            categoria = datos.texto("categoria"),
            id = datos.entero("id")
        )

    fun repartidor(
        repartidor: Repartidor,
        id: Int
    ): Map<String, Any?> = mapOf(
        "id" to id,
        "nombre" to repartidor.nombre,
        "contacto" to repartidor.contacto
    )

    fun repartidor(datos: Map<String, Any?>): Repartidor =
        Repartidor(
            nombre = datos.texto("nombre"),
            contacto = datos.texto("contacto"),
            posicion = datos.entero("id")
        )

    fun pedido(pedido: Pedido): Map<String, Any?> = mapOf(
        "id" to pedido.id,
        "clienteId" to pedido.cliente.id,
        "cliente" to cliente(pedido.cliente),
        "productos" to pedido.productos.map {
            producto(it)
        },
        "notas" to pedido.notas,
        "fecha" to pedido.fecha.toString(),
        "estado" to pedido.estado.name
    )

    fun pedido(datos: Map<String, Any?>): Pedido =
        Pedido(
            id = datos.entero("id"),
            cliente = cliente(mapa(datos["cliente"])),
            productos = requireNotNull(
                datos["productos"] as? List<*>
            ).map {
                producto(mapa(it))
            },
            notas = datos["notas"] as? String,
            fecha = LocalDate.parse(datos.texto("fecha")),
            estado = EstadoPedido.valueOf(
                datos.texto("estado")
            )
        )
}
