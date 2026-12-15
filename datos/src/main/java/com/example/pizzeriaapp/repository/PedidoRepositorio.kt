package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow

interface PedidoRepositorio {

    val pedidosRegistrados: StateFlow<List<Pedido>>

    fun obtenerPedido(pedidoId: Int): Pedido? =
        pedidosRegistrados.value.firstOrNull {
            it.id == pedidoId
        }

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
