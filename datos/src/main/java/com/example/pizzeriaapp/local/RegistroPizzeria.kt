package com.example.pizzeriaapp.local

import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.EstadoPedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import java.time.LocalDate
import java.util.Collections

internal class RegistroPizzeria {

    private val clientes = mutableListOf<Cliente>()
    private val productos = mutableListOf<Producto>()
    private val pedidos = mutableListOf<Pedido>()

    fun registrarCliente(cliente: Cliente) {
        clientes.add(
            Cliente(
                nombre = cliente.nombre,
                direccion = cliente.direccion,
                telefono = cliente.telefono,
                correo = cliente.correo,
                id = clientes.size + 1
            )
        )
    }

    fun registrarProducto(producto: Producto) {
        productos.add(
            Producto(
                nombre = producto.nombre,
                precio = producto.precio,
                ingredientes = producto.ingredientes.toMap(),
                categoria = producto.categoria,
                id = productos.size + 1
            )
        )
    }

    fun listarClientes(): List<Cliente> = clientes.toList()

    fun listarProductos(): List<Producto> = productos.toList()

    fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        fecha: LocalDate
    ): Pedido {
        val cliente = clientes.firstOrNull {
            it.id == clienteId
        } ?: throw IllegalArgumentException(
            "El cliente seleccionado no existe."
        )

        require(productoIds.isNotEmpty()) {
            "Selecciona al menos un producto."
        }

        val productosSeleccionados = productoIds.map { id ->
            productos.firstOrNull {
                it.id == id
            } ?: throw IllegalArgumentException(
                "El producto seleccionado no existe: $id."
            )
        }

        val pedido = Pedido(
            id = pedidos.size + 1,
            cliente = cliente,
            productos = productosSeleccionados,
            notas = notas?.trim()?.takeIf { it.isNotEmpty() },
            fecha = fecha
        )

        pedidos.add(pedido)
        return pedido
    }

    fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido {
        val indice = pedidos.indexOfFirst {
            it.id == pedidoId
        }

        require(indice >= 0) {
            "El pedido seleccionado no existe: $pedidoId."
        }

        val actualizado =
            pedidos[indice].cambiarEstado(nuevoEstado)

        pedidos[indice] = actualizado

        return actualizado
    }

    fun listarPedidos(): List<Pedido> =
        Collections.unmodifiableList(pedidos.toList())

    fun resumen(): ResumenPizzeria {
        return ResumenPizzeria(
            totalClientes = clientes.size,
            totalPedidos = pedidos.size,
            ultimoCliente = clientes.lastOrNull()?.nombre
        )
    }
}