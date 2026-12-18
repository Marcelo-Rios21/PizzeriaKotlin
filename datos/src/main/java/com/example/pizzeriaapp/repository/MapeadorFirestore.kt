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
        "correo" to cliente.correo,
        "preferenciasCompra" to cliente.preferenciasCompra
    )

    fun cliente(datos: Map<String, Any?>): Cliente =
        Cliente(
            nombre = datos.texto("nombre"),
            direccion = datos.texto("direccion"),
            telefono = datos.texto("telefono"),
            correo = datos.texto("correo"),
            preferenciasCompra = datos["preferenciasCompra"] as? String ?: "",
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
        "categoria" to producto.categoria,
        "tamano" to producto.tamano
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
            tamano = datos["tamano"] as? String ?: "Sin especificar",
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
        "estado" to pedido.estado.name,
        "preferenciasEntrega" to pedido.preferenciasEntrega,
        "entregaEstimadaMillis" to pedido.entregaEstimadaMillis,
        "repartidor" to pedido.repartidor?.let {
            repartidor(it, it.posicion)
        },
        "historial" to historial(pedido),
        "eliminado" to pedido.eliminado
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
            preferenciasEntrega = datos["preferenciasEntrega"] as? String,
            entregaEstimadaMillis =
                (datos["entregaEstimadaMillis"] as? Number)?.toLong(),
            repartidor = datos["repartidor"]?.let {
                repartidor(mapa(it))
            },
            eliminado = datos["eliminado"] as? Boolean ?: false,
            historial = datos["historial"]?.let { valor ->
                requireNotNull(valor as? List<*>).map {
                    evento(mapa(it))
                }
            } ?: emptyList(),
            fecha = LocalDate.parse(datos.texto("fecha")),
            estado = EstadoPedido.valueOf(
                datos.texto("estado")
            )
        )

    fun historial(pedido: Pedido): List<Map<String, Any?>> =
        pedido.historial.map { evento ->
            mapOf(
                "tipo" to evento.tipo.name,
                "detalle" to evento.detalle,
                "fechaHora" to evento.fechaHora,
                "actorUid" to evento.actorUid
            )
        }

    private fun evento(datos: Map<String, Any?>): EventoPedido =
        EventoPedido(
            tipo = TipoEventoPedido.valueOf(datos.texto("tipo")),
            detalle = datos.texto("detalle"),
            fechaHora = requireNotNull(datos["fechaHora"] as? Number).toLong(),
            actorUid = datos.texto("actorUid")
        )
}
