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

    private var ultimoClienteId = 0
    private var ultimoProductoId = 0

    fun registrarCliente(cliente: Cliente) {
        clientes.add(
            cliente.conId(++ultimoClienteId)
        )
    }

    fun registrarProducto(producto: Producto) {
        productos.add(
            producto.conId(++ultimoProductoId)
        )
    }

    fun listarClientes(): List<Cliente> = clientes.toList()

    fun listarProductos(): List<Producto> = productos.toList()

    fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        fecha: LocalDate,
        preferenciasEntrega: String? = null,
        entregaEstimadaMillis: Long? = null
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
            fecha = fecha,
            preferenciasEntrega = preferenciasEntrega?.trim()
                ?.takeIf { it.isNotEmpty() },
            entregaEstimadaMillis = entregaEstimadaMillis
        ).registrarCreacion()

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
        Collections.unmodifiableList(pedidos.filterNot { it.eliminado })

    fun resumen(): ResumenPizzeria {
        return ResumenPizzeria(
            totalClientes = clientes.size,
            totalPedidos = pedidos.count { !it.eliminado },
            ultimoCliente = clientes.lastOrNull()?.nombre
        )
    }

    fun actualizarCliente(cliente: Cliente) {
        val indice = clientes.indexOfFirst { it.id == cliente.id }
        require(indice >= 0) { "El cliente no existe." }
        clientes[indice] = cliente
    }

    fun eliminarCliente(id: Int) {
        require(clientes.removeAll { it.id == id }) {
            "El cliente no existe."
        }
    }

    fun actualizarProducto(producto: Producto) {
        val indice = productos.indexOfFirst { it.id == producto.id }
        require(indice >= 0) { "El producto no existe." }
        productos[indice] = producto
    }

    fun eliminarProducto(id: Int) {
        require(productos.removeAll { it.id == id }) {
            "El producto no existe."
        }
    }

    fun listarArchivados(): List<Pedido> =
        Collections.unmodifiableList(pedidos.filter { it.eliminado })

    fun modificarPedido(
        id: Int,
        operacion: (Pedido) -> Pedido
    ): Pedido {
        val indice = pedidos.indexOfFirst { it.id == id }
        require(indice >= 0) { "El pedido no existe." }

        val actualizado = operacion(pedidos[indice])
        pedidos[indice] = actualizado
        return actualizado
    }

    fun editarPedido(
        pedidoId: Int,
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido {
        val cliente = clientes.firstOrNull { it.id == clienteId }
            ?: throw IllegalArgumentException("El cliente no existe.")

        val seleccion = productoIds.map { id ->
            productos.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("El producto no existe: $id.")
        }

        return modificarPedido(pedidoId) {
            it.editar(
                cliente, seleccion, notas,
                preferenciasEntrega, entregaEstimadaMillis
            )
        }
    }
}
