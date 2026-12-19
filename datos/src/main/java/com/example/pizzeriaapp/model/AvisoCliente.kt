package com.example.pizzeriaapp.model

enum class TipoAviso {
    PEDIDO,
    PROXIMIDAD,
    RECORDATORIO,
    PROMOCION
}

data class AvisoCliente(
    val clave: String,
    val tipo: TipoAviso,
    val titulo: String,
    val mensaje: String,
    val fechaHora: Long
)
