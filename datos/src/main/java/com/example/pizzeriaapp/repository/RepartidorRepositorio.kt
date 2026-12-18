package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.Repartidor
import kotlinx.coroutines.flow.StateFlow

interface RepartidorRepositorio {

    val repartidoresRegistrados: StateFlow<List<Repartidor>>

    suspend fun registrarRepartidor(repartidor: Repartidor)
}
