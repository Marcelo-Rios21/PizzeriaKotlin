package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class FormularioPromocion(
    val titulo: String = "",
    val mensaje: String = "",
    val dias: String = "7"
)

class PromocionesViewModel(
    private val autenticacion: AutenticacionRepositorio,
    private val repositorio: PromocionesRepositorio,
    private val soloCliente: Boolean = false
) : OperacionViewModel() {

    private val _estado =
        MutableStateFlow<EstadoPromociones>(EstadoPromociones.SinAcceso)

    val estado = _estado.asStateFlow()

    private val _formulario = MutableStateFlow(FormularioPromocion())
    val formulario = _formulario.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje = _mensaje.asStateFlow()

    private val reintentos = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(
                autenticacion.sesion,
                reintentos
            ) { sesion, _ -> sesion }.collectLatest { sesion ->

                val usuario = (
                    sesion as? EstadoSesion.Autenticada
                )?.usuario

                _estado.value = EstadoPromociones.SinAcceso

                if (
                    usuario == null ||
                    (soloCliente && usuario.rol != RolUsuario.CLIENTE)
                ) {
                    return@collectLatest
                }

                try {
                    repositorio.observarPromociones(usuario).collect {
                        _estado.value = it
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    _estado.value = EstadoPromociones.Error(
                        "No se pudieron consultar las promociones."
                    )
                }
            }
        }
    }

    fun cambiarTitulo(valor: String) {
        _formulario.value = _formulario.value.copy(titulo = valor)
    }

    fun cambiarMensaje(valor: String) {
        _formulario.value = _formulario.value.copy(mensaje = valor)
    }

    fun cambiarDias(valor: String) {
        _formulario.value = _formulario.value.copy(dias = valor)
    }

    fun publicar() = ejecutar {
        val datos = _formulario.value

        try {
            val dias = requireNotNull(datos.dias.toIntOrNull()) {
                "Ingresa una cantidad de dias valida."
            }

            repositorio.publicarPromocion(
                datos.titulo, datos.mensaje, dias
            )

            _formulario.value = FormularioPromocion()
            _mensaje.value = "Promocion publicada."

        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _mensaje.value =
                error.message ?: "No se pudo publicar la promocion."
        }
    }

    fun desactivar(id: String) = ejecutar {
        try {
            repositorio.desactivarPromocion(id)
            _mensaje.value = "Promocion desactivada."
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _mensaje.value = "No se pudo desactivar la promocion."
        }
    }

    fun reintentar() {
        reintentos.value++
    }

    class Factory(
        private val autenticacion: AutenticacionRepositorio,
        private val repositorio: PromocionesRepositorio,
        private val soloCliente: Boolean = false
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            require(modelClass == PromocionesViewModel::class.java)

            return PromocionesViewModel(
                autenticacion, repositorio, soloCliente
            ) as T
        }
    }
}
