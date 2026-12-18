package com.example.pizzeriaapp.model

enum class RolUsuario {
    PERSONAL,
    CLIENTE
}

data class SesionUsuario(
    val uid: String,
    val correo: String,
    val rol: RolUsuario,
    val clienteId: Int? = null
)

sealed interface EstadoSesion {

    data object Verificando : EstadoSesion

    data class SinSesion(
        val mensaje: String? = null
    ) : EstadoSesion

    data class Autenticada(
        val usuario: SesionUsuario
    ) : EstadoSesion
}
