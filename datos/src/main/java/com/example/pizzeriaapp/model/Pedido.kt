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
    val estado: EstadoPedido = EstadoPedido.PENDIENTE
) {
    val productos: List<Producto> =
        Collections.unmodifiableList(productos.toList())

    val subtotal: Double = this.productos.sumOf { it.precio }

    val descuento: Double = if (this.productos.size > 3) {
        subtotal * 0.10
    } else {
        0.0
    }

    // Promocion de ejemplo: diciembre de 2026
    private val periodoPromocional =
        LocalDate.of(2026, 12, 1)..LocalDate.of(2026, 12, 31)

    val promocionActiva: Boolean =
        fecha in periodoPromocional &&
        this.productos.any {
            it.javaClass.isAnnotationPresent(Promocionable::class.java)
        }

    val descuentoPromocional: Double = if (promocionActiva) {
        (subtotal - descuento) * 0.05
    } else {
        0.0
    }

    // Tasa de ejemplo: 19% despues de ambos descuentos
    val impuestos: Double =
        (subtotal - descuento - descuentoPromocional) * 0.19

    fun calcularTotal(): Double {
        return subtotal - descuento - descuentoPromocional + impuestos
    }

    operator fun component1(): Cliente = cliente

    operator fun component2(): List<Producto> = productos

    operator fun component3(): Double = calcularTotal()

    fun cambiarEstado(nuevoEstado: EstadoPedido): Pedido {
        check(estado.permiteTransicion(nuevoEstado)) {
            "Transicion no permitida: ${estado.etiqueta} -> ${nuevoEstado.etiqueta}."
        }

        return Pedido(
            id = id,
            cliente = cliente,
            productos = productos,
            notas = notas,
            fecha = fecha,
            estado = nuevoEstado
        )
    }

    operator fun plus(otro: Pedido): Pedido {
        require(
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

        return Pedido(
            id = id,
            cliente = cliente,
            productos = productos + otro.productos,
            notas = listOfNotNull(notas, otro.notas)
                .joinToString(" | ")
                .takeIf { it.isNotEmpty() },
            fecha = fecha
        )
    }
}
