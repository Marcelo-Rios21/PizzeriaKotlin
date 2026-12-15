package com.example.pizzeriaapp.model

class Repartidor(
    nombre: String,
    contacto: String,
    val posicion: Int = 0
) : Usuario(nombre, contacto) {

    override fun mostrarContacto(): String {
        return "Repartidor: $nombre - $contacto"
    }

    fun entregarPedido(pedido: Pedido): Pedido =
        pedido.cambiarEstado(EstadoPedido.EN_CAMINO)
}
