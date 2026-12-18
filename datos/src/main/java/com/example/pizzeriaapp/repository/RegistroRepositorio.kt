package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Cliente
import kotlinx.coroutines.flow.StateFlow

interface RegistroRepositorio {

    val clientesRegistrados: StateFlow<List<Cliente>>

    suspend fun registrarCliente(cliente: Cliente)

}
