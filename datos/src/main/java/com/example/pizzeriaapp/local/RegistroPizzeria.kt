package com.example.pizzeriaapp.local

import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import java.time.LocalDate

internal class RegistroPizzeria {

    private val clientes = mutableListOf<Cliente>()
    private val productos = mutableListOf<Producto>()
    private val pedidos = mutableListOf<Pedido>()

    fun registrarCliente(cliente: Cliente) {
        clientes.add(cliente)
    }

    fun registrarProducto(producto: Producto) {
        productos.add(producto)
    }

    fun registrarPedido(fecha: LocalDate = LocalDate.now()): Pedido {
        val cliente = clientes.lastOrNull()
            ?: throw IllegalStateException("Primero registra un cliente.")

        val producto = productos.lastOrNull()
            ?: throw IllegalStateException("Primero registra un producto.")

        val pedido = Pedido(
            id = pedidos.size + 1,
            cliente = cliente,
            productos = listOf(producto),
            fecha = fecha
        )

        pedidos.add(pedido)
        return pedido
    }

    fun resumen(): ResumenPizzeria {
        return ResumenPizzeria(
            totalClientes = clientes.size,
            totalPedidos = pedidos.size,
            ultimoCliente = clientes.lastOrNull()?.nombre
        )
    }
}