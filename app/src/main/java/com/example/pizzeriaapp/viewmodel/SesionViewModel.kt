package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.repository.AutenticacionRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EstadoAcceso(
    val correo: String = "",
    val clave: String = "",
    val ocupado: Boolean = false,
    val mensaje: String? = null
)

class SesionViewModel(
    private val repositorio: AutenticacionRepositorio
) : ViewModel() {

    val sesion = repositorio.sesion

    private val _acceso = MutableStateFlow(
        EstadoAcceso()
    )

    val acceso = _acceso.asStateFlow()

    fun cambiarCorreo(valor: String) {
        _acceso.value = _acceso.value.copy(
            correo = valor,
            mensaje = null
        )
    }

    fun cambiarClave(valor: String) {
        _acceso.value = _acceso.value.copy(
            clave = valor,
            mensaje = null
        )
    }

    fun ingresar() {
        val actual = _acceso.value

        if (actual.ocupado) return

        if (!correoValido(actual.correo) ||
            actual.clave.isBlank()
        ) {
            informar("Completa el correo y la contrasena.")
            return
        }

        ejecutar("No fue posible iniciar sesion. Revisa tus credenciales.") {
            repositorio.iniciarSesion(
                actual.correo,
                actual.clave
            )

            _acceso.value = EstadoAcceso(
                correo = actual.correo
            )
        }
    }

    fun recuperarContrasena() {
        val correo = _acceso.value.correo.trim()

        if (_acceso.value.ocupado) return

        if (!correoValido(correo)) {
            informar("Ingresa un correo electronico valido.")
            return
        }

        ejecutar("No fue posible procesar la solicitud.") {
            repositorio.recuperarContrasena(correo)

            informar(
                "Si existe una cuenta asociada, recibiras un correo de recuperacion."
            )
        }
    }

    fun cerrarSesion() {
        repositorio.cerrarSesion()
        _acceso.value = EstadoAcceso()
    }

    private fun informar(mensaje: String) {
        _acceso.value = _acceso.value.copy(
            mensaje = mensaje
        )
    }

    private fun correoValido(correo: String): Boolean =
        Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
            .matches(correo.trim())

    private fun ejecutar(
        mensajeError: String,
        operacion: suspend () -> Unit
    ) {
        _acceso.value = _acceso.value.copy(
            ocupado = true,
            mensaje = null
        )

        viewModelScope.launch {
            try {
                operacion()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                informar(mensajeError)
            } finally {
                _acceso.value = _acceso.value.copy(
                    ocupado = false
                )
            }
        }
    }

    class Factory(
        private val repositorio: AutenticacionRepositorio
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            require(
                modelClass == SesionViewModel::class.java
            )
            return SesionViewModel(repositorio) as T
        }
    }
}
