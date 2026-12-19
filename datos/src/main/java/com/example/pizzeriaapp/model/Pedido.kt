package com.example.pizzeriaapp.model

import java.time.LocalDate
import java.util.Collections

@Promocionable
class Pedido(
    val id: Int,
    val cliente: Cliente,
    productos: List<Producto>,
    val notas: String? = null,
    val fecha: LocalDate = LocalDate.now(),
    val estado: EstadoPedido = EstadoPedido.PENDIENTE,
    val preferenciasEntrega: String? = null,
    val entregaEstimadaMillis: Long? = null,
    val repartidor: Repartidor? = null,
    historial: List<EventoPedido> = emptyList(),
    val eliminado: Boolean = false
) {
    val productos: List<Producto> =
        Collections.unmodifiableList(productos.toList())

    val historial: List<EventoPedido> =
        Collections.unmodifiableList(historial.toList())

    val subtotal: Double = this.productos.sumOf { it.precio }

    val descuento: Double =
        if (this.productos.size > 3) subtotal * 0.10 else 0.0

    private val periodoPromocional =
        LocalDate.of(2026, 12, 1)..LocalDate.of(2026, 12, 31)

    val promocionActiva: Boolean =
        fecha in periodoPromocional &&
            this.productos.any {
                it.javaClass.isAnnotationPresent(Promocionable::class.java)
            }

    val descuentoPromocional: Double =
        if (promocionActiva) (subtotal - descuento) * 0.05 else 0.0

    val impuestos: Double =
        (subtotal - descuento - descuentoPromocional) * 0.19

    fun calcularTotal(): Double =
        subtotal - descuento - descuentoPromocional + impuestos

    operator fun component1(): Cliente = cliente
    operator fun component2(): List<Producto> = productos
    operator fun component3(): Double = calcularTotal()

    private fun copiar(
        cliente: Cliente = this.cliente,
        productos: List<Producto> = this.productos,
        notas: String? = this.notas,
        estado: EstadoPedido = this.estado,
        preferenciasEntrega: String? = this.preferenciasEntrega,
        entregaEstimadaMillis: Long? = this.entregaEstimadaMillis,
        repartidor: Repartidor? = this.repartidor,
        historial: List<EventoPedido> = this.historial,
        eliminado: Boolean = this.eliminado
    ): Pedido = Pedido(
        id = id,
        cliente = cliente,
        productos = productos,
        notas = notas,
        fecha = fecha,
        estado = estado,
        preferenciasEntrega = preferenciasEntrega,
        entregaEstimadaMillis = entregaEstimadaMillis,
        repartidor = repartidor,
        historial = historial,
        eliminado = eliminado
    )

    private fun nuevoHistorial(
        tipo: TipoEventoPedido,
        detalle: String,
        actorUid: String
    ): List<EventoPedido> = historial + EventoPedido(
        tipo = tipo,
        detalle = detalle.take(1000),
        fechaHora = System.currentTimeMillis(),
        actorUid = actorUid
    )

    private fun resumenProductos(lista: List<Producto>): String =
        lista.groupBy { it.id }.values.joinToString(", ") {
            "${it.size} x ${it.first().nombre}"
        }

    fun registrarCreacion(actorUid: String = "LOCAL"): Pedido =
        copiar(
            historial = nuevoHistorial(
                TipoEventoPedido.CREADO,
                "Pedido registrado. Cliente #${cliente.id}. " +
                    resumenProductos(productos),
                actorUid
            )
        )

    fun faltaRepartidorPara(destino: EstadoPedido): Boolean =
        destino in setOf(
            EstadoPedido.EN_CAMINO,
            EstadoPedido.ENTREGADO
        ) && (repartidor?.posicion ?: 0) <= 0

    fun cambiarEstado(
        nuevoEstado: EstadoPedido,
        actorUid: String = "LOCAL"
    ): Pedido {
        check(!eliminado) {
            "El pedido esta archivado."
        }

        check(estado.permiteTransicion(nuevoEstado)) {
            "Transicion no permitida: ${estado.etiqueta} -> ${nuevoEstado.etiqueta}."
        }

        check(!faltaRepartidorPara(nuevoEstado)) {
            "Debes asignar un repartidor antes de continuar el despacho."
        }

        return copiar(
            estado = nuevoEstado,
            historial = nuevoHistorial(
                TipoEventoPedido.ESTADO,
                "${estado.etiqueta} -> ${nuevoEstado.etiqueta}",
                actorUid
            )
        )
    }

    fun editar(
        cliente: Cliente,
        productos: List<Producto>,
        notas: String?,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?,
        actorUid: String = "LOCAL"
    ): Pedido {
        check(!eliminado && estado == EstadoPedido.PENDIENTE) {
            "Solo se pueden editar pedidos pendientes."
        }

        require(productos.isNotEmpty()) {
            "Selecciona al menos un producto."
        }

        val detalle =
            "Cliente #${this.cliente.id} -> #${cliente.id}. " +
                "Productos: ${resumenProductos(this.productos)} -> " +
                "${resumenProductos(productos)}. " +
                "Observaciones: ${this.notas.orEmpty()} -> ${notas.orEmpty()}. " +
                "Entrega: ${this.preferenciasEntrega.orEmpty()} -> " +
                preferenciasEntrega.orEmpty()

        return copiar(
            cliente = cliente,
            productos = productos,
            notas = notas?.trim()?.takeIf { it.isNotEmpty() },
            preferenciasEntrega = preferenciasEntrega?.trim()
                ?.takeIf { it.isNotEmpty() },
            entregaEstimadaMillis = entregaEstimadaMillis,
            historial = nuevoHistorial(
                TipoEventoPedido.EDITADO, detalle, actorUid
            )
        )
    }

    fun asignarRepartidor(
        nuevo: Repartidor,
        actorUid: String = "LOCAL"
    ): Pedido {
        check(!eliminado && estado != EstadoPedido.CANCELADO &&
            estado != EstadoPedido.ENTREGADO) {
            "El pedido no permite asignaciones."
        }

        require(nuevo.posicion > 0) {
            "Selecciona un repartidor registrado."
        }

        return copiar(
            repartidor = nuevo,
            historial = nuevoHistorial(
                TipoEventoPedido.ASIGNADO,
                "${repartidor?.nombre ?: "Sin asignar"} -> ${nuevo.nombre}",
                actorUid
            )
        )
    }

    fun puedeEliminarse(): Boolean =
        !eliminado && estado in setOf(
            EstadoPedido.PENDIENTE,
            EstadoPedido.CANCELADO,
            EstadoPedido.ENTREGADO
        )

    fun eliminar(actorUid: String = "LOCAL"): Pedido {
        check(puedeEliminarse()) {
            "Finaliza o cancela el pedido antes de eliminarlo."
        }

        return copiar(
            eliminado = true,
            historial = nuevoHistorial(
                TipoEventoPedido.ELIMINADO,
                "Pedido retirado de la operacion diaria.",
                actorUid
            )
        )
    }

    operator fun plus(otro: Pedido): Pedido {
        require(
            !eliminado && !otro.eliminado &&
                estado == EstadoPedido.PENDIENTE &&
                otro.estado == EstadoPedido.PENDIENTE
        ) {
            "Solo se pueden combinar pedidos pendientes."
        }

        val mismoCliente = when {
            cliente.id > 0 && otro.cliente.id > 0 ->
                cliente.id == otro.cliente.id
            cliente.id == 0 && otro.cliente.id == 0 ->
                cliente == otro.cliente
            else -> false
        }

        require(mismoCliente) {
            "Solo se pueden combinar pedidos del mismo cliente."
        }

        require(fecha == otro.fecha) {
            "Solo se pueden combinar pedidos de la misma fecha."
        }

        return copiar(
            productos = productos + otro.productos,
            notas = listOfNotNull(notas, otro.notas)
                .joinToString(" | ")
                .takeIf { it.isNotEmpty() }
        )
    }
}
