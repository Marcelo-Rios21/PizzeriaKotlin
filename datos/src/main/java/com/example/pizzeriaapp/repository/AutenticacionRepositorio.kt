package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.EstadoSesion
import kotlinx.coroutines.flow.StateFlow

interface AutenticacionRepositorio {

    val sesion: StateFlow<EstadoSesion>

    suspend fun iniciarSesion(
        correo: String,
        clave: String
    )

    suspend fun recuperarContrasena(
        correo: String
    )

    fun cerrarSesion()
}
