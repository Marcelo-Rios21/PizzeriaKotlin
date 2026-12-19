package com.example.pizzeriaapp.model

import java.time.LocalDate

data class LineaPortal(
    val nombre: String,
    val categoria: String,
    val tamano: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val ingredientes: Map<String, Int>
)

data class ActividadPortal(
    val fechaHora: Long,
    val detalle: String
)

data class PedidoPortal(
    val id: Int,
    val clienteId: Int,
    val fecha: LocalDate,
    val estado: EstadoPedido,
    val productos: List<LineaPortal>,
    val total: Double,
    val preferenciasEntrega: String?,
    val entregaEstimadaMillis: Long?,
    val archivado: Boolean,
    val revision: Int,
    val actividad: List<ActividadPortal>
) {
    fun estaEnCurso(): Boolean =
        !archivado &&
            estado != EstadoPedido.ENTREGADO &&
            estado != EstadoPedido.CANCELADO

    companion object {
        fun desde(pedido: Pedido): PedidoPortal = PedidoPortal(
            id = pedido.id,
            clienteId = pedido.cliente.id,
            fecha = pedido.fecha,
            estado = pedido.estado,
            productos = pedido.productos.groupBy { it.id }
                .values.map { grupo ->
                    val producto = grupo.first()

                    LineaPortal(
                        nombre = producto.nombre,
                        categoria = producto.categoria,
                        tamano = producto.tamano,
                        cantidad = grupo.size,
                        precioUnitario = producto.precio,
                        ingredientes = producto.ingredientes.toMap()
                    )
                },
            total = pedido.calcularTotal(),
            preferenciasEntrega = pedido.preferenciasEntrega,
            entregaEstimadaMillis = pedido.entregaEstimadaMillis,
            archivado = pedido.eliminado,
            revision = pedido.historial.size,
            actividad = pedido.historial.mapNotNull { evento ->
                when (evento.tipo) {
                    TipoEventoPedido.CREADO ->
                        ActividadPortal(
                            evento.fechaHora,
                            "Pedido registrado."
                        )

                    TipoEventoPedido.ESTADO ->
                        ActividadPortal(
                            evento.fechaHora,
                            evento.detalle
                        )

                    TipoEventoPedido.EDITADO ->
                        ActividadPortal(
                            evento.fechaHora,
                            "Pedido actualizado."
                        )

                    TipoEventoPedido.ASIGNADO ->
                        ActividadPortal(
                            evento.fechaHora,
                            "Entrega coordinada."
                        )

                    TipoEventoPedido.ELIMINADO ->
                        ActividadPortal(
                            evento.fechaHora,
                            "Pedido archivado."
                        )
                }
            }
        )
    }
}
