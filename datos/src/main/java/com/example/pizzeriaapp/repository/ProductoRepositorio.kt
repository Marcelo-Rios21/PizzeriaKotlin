package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Producto
import kotlinx.coroutines.flow.StateFlow

interface ProductoRepositorio {

    val productosRegistrados: StateFlow<List<Producto>>

    suspend fun registrarProducto(producto: Producto)

    suspend fun actualizarProducto(producto: Producto)
    suspend fun eliminarProducto(id: Int)
}
