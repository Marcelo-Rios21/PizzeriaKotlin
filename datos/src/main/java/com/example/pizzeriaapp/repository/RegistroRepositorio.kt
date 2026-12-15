package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Cliente
import kotlinx.coroutines.flow.StateFlow

interface RegistroRepositorio {

    val clientesRegistrados: StateFlow<List<Cliente>>

    fun registrarCliente(cliente: Cliente)

}
