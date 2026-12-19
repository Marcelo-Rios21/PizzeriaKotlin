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
        pedido.asignarRepartidor(this).cambiarEstado(EstadoPedido.EN_CAMINO)

    fun conId(nuevoId: Int): Repartidor =
        Repartidor(nombre, contacto, nuevoId)

    override fun equals(other: Any?): Boolean =
        other is Repartidor &&
            posicion == other.posicion &&
            nombre == other.nombre &&
            contacto == other.contacto

    override fun hashCode(): Int =
        listOf(posicion, nombre, contacto).hashCode()
}
