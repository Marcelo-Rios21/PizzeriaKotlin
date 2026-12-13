package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import java.time.LocalDate

interface PedidoRepositorio {

    fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String? = null,
        fecha: LocalDate = LocalDate.now()
    ): Pedido

    fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido

    fun cancelarPedido(pedidoId: Int): Pedido =
        actualizarEstadoPedido(
            pedidoId,
            EstadoPedido.CANCELADO
        )
}
