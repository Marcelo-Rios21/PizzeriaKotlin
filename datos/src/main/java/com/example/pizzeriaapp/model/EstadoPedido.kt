package com.example.pizzeriaapp.model

enum class EstadoPedido(val etiqueta: String) {

    PENDIENTE("Pendiente"),
    EN_PREPARACION("En preparación"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    fun transicionesPermitidas(): Set<EstadoPedido> =
        when (this) {
            PENDIENTE -> setOf(
                EN_PREPARACION,
                CANCELADO
            )

            EN_PREPARACION -> setOf(
                EN_CAMINO,
                CANCELADO
            )

            EN_CAMINO -> setOf(ENTREGADO)

            ENTREGADO,
            CANCELADO -> emptySet()
        }

    fun permiteTransicion(
        nuevoEstado: EstadoPedido
    ): Boolean =
        nuevoEstado in transicionesPermitidas()
}
