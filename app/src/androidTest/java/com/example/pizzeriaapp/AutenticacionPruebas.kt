package com.example.pizzeriaapp

import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.model.SesionUsuario
import com.example.pizzeriaapp.repository.AutenticacionRepositorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AutenticacionPruebas : AutenticacionRepositorio {

    private val personal = SesionUsuario(
        uid = "personal-pruebas",
        correo = "personal@ejemplo.cl",
        rol = RolUsuario.PERSONAL
    )

    private val _sesion = MutableStateFlow<EstadoSesion>(
        EstadoSesion.Autenticada(personal)
    )

    override val sesion = _sesion.asStateFlow()

    fun autorizarPersonal() {
        _sesion.value = EstadoSesion.Autenticada(personal)
    }

    override suspend fun iniciarSesion(
        correo: String,
        clave: String
    ) {
        require(clave == "Prueba123!") {
            "Credenciales invalidas."
        }

        val usuario = when (correo) {
            personal.correo -> personal
            "cliente@ejemplo.cl" -> SesionUsuario(
                uid = "cliente-pruebas",
                correo = correo,
                rol = RolUsuario.CLIENTE,
                clienteId = 1
            )
            else -> throw IllegalArgumentException(
                "Credenciales invalidas."
            )
        }

        _sesion.value = EstadoSesion.Autenticada(usuario)
    }

    override suspend fun recuperarContrasena(
        correo: String
    ) = Unit

    override fun cerrarSesion() {
        _sesion.value = EstadoSesion.SinSesion()
    }
}
