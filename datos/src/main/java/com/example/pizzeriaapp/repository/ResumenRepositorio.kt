package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.ResumenPizzeria
import kotlinx.coroutines.flow.StateFlow

interface ResumenRepositorio {

    val resumen: StateFlow<ResumenPizzeria>
}
