package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.*
import java.time.LocalDate

internal object MapeadorPortal {

    private fun mapa(valor: Any?): Map<String, Any?> {
        val datos = requireNotNull(valor as? Map<*, *>)

        return datos.entries.associate {
            require(it.key is String)
            it.key as String to it.value
        }
    }

    private fun Map<String, Any?>.texto(campo: String): String =
        requireNotNull(this[campo] as? String)

    private fun Map<String, Any?>.numero(campo: String): Number =
        requireNotNull(this[campo] as? Number)

    fun documento(pedido: PedidoPortal): Map<String, Any?> = mapOf(
        "id" to pedido.id,
        "clienteId" to pedido.clienteId,
        "fecha" to pedido.fecha.toString(),
        "estado" to pedido.estado.name,
        "productos" to pedido.productos.map { linea ->
            mapOf(
                "nombre" to linea.nombre,
                "categoria" to linea.categoria,
                "tamano" to linea.tamano,
                "cantidad" to linea.cantidad,
                "precioUnitario" to linea.precioUnitario,
                "ingredientes" to linea.ingredientes
            )
        },
        "total" to pedido.total,
        "preferenciasEntrega" to pedido.preferenciasEntrega,
        "entregaEstimadaMillis" to pedido.entregaEstimadaMillis,
        "archivado" to pedido.archivado,
        "revision" to pedido.revision,
        "actividad" to pedido.actividad.map {
            mapOf(
                "fechaHora" to it.fechaHora,
                "detalle" to it.detalle
            )
        }
    )

    fun pedido(datos: Map<String, Any?>): PedidoPortal =
        PedidoPortal(
            id = datos.numero("id").toInt(),
            clienteId = datos.numero("clienteId").toInt(),
            fecha = LocalDate.parse(datos.texto("fecha")),
            estado = EstadoPedido.valueOf(datos.texto("estado")),
            productos = requireNotNull(
                datos["productos"] as? List<*>
            ).map {
                val linea = mapa(it)

                LineaPortal(
                    nombre = linea.texto("nombre"),
                    categoria = linea.texto("categoria"),
                    tamano = linea.texto("tamano"),
                    cantidad = linea.numero("cantidad").toInt(),
                    precioUnitario = linea.numero("precioUnitario").toDouble(),
                    ingredientes = mapa(
                        linea["ingredientes"]
                    ).mapValues { ingrediente ->
                        requireNotNull(
                            ingrediente.value as? Number
                        ).toInt()
                    }
                )
            },
            total = datos.numero("total").toDouble(),
            preferenciasEntrega = datos["preferenciasEntrega"] as? String,
            entregaEstimadaMillis =
                (datos["entregaEstimadaMillis"] as? Number)?.toLong(),
            archivado = datos["archivado"] as? Boolean ?: false,
            revision = datos.numero("revision").toInt(),
            actividad = requireNotNull(
                datos["actividad"] as? List<*>
            ).map {
                val evento = mapa(it)

                ActividadPortal(
                    fechaHora = evento.numero("fechaHora").toLong(),
                    detalle = evento.texto("detalle")
                )
            }
        )
}
