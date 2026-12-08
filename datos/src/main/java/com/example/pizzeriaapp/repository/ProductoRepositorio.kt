package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Producto

interface ProductoRepositorio {

    fun registrarProducto(producto: Producto)
}
