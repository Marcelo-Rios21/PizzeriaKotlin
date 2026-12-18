package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow

interface PedidoRepositorio {

    val pedidosRegistrados: StateFlow<List<Pedido>>
    val pedidosArchivados: StateFlow<List<Pedido>>

    fun obtenerPedido(pedidoId: Int): Pedido? =
        pedidosRegistrados.value.firstOrNull { it.id == pedidoId }

    suspend fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String? = null,
        fecha: LocalDate = LocalDate.now(),
        preferenciasEntrega: String? = null,
        entregaEstimadaMillis: Long? = null
    ): Pedido

    suspend fun editarPedido(
        pedidoId: Int,
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido

    suspend fun asignarRepartidor(
        pedidoId: Int,
        repartidorId: Int
    ): Pedido

    suspend fun eliminarPedido(pedidoId: Int): Pedido

    suspend fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido

    suspend fun cancelarPedido(pedidoId: Int): Pedido =
        actualizarEstadoPedido(pedidoId, EstadoPedido.CANCELADO)
}
