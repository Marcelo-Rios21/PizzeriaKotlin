package com.example.pizzeriaapp.model

enum class TipoEventoPedido(val etiqueta: String) {
    CREADO("Pedido creado"),
    EDITADO("Pedido editado"),
    ASIGNADO("Repartidor asignado"),
    ESTADO("Cambio de estado"),
    ELIMINADO("Pedido archivado")
}

data class EventoPedido(
    val tipo: TipoEventoPedido,
    val detalle: String,
    val fechaHora: Long,
    val actorUid: String
)
