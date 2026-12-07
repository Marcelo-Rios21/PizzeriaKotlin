package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import java.time.LocalDate

interface RegistroRepositorio {

    fun registrarCliente(cliente: Cliente)

    fun registrarPedido(
        fecha: LocalDate = LocalDate.now()
    ): Pedido
}
