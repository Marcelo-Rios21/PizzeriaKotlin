package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.repository.AutenticacionRepositorio
import com.example.pizzeriaapp.repository.PortalRepositorio
import com.example.pizzeriaapp.repository.EstadoPortal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PortalViewModel(
    private val autenticacion: AutenticacionRepositorio,
    private val repositorio: PortalRepositorio
) : OperacionViewModel() {

    private val _estado =
        MutableStateFlow<EstadoPortal>(EstadoPortal.SinAcceso)

    val estado = _estado.asStateFlow()

    private val reintentos = MutableStateFlow(0)

    private val _mensajeSincronizacion =
        MutableStateFlow<String?>(null)

    val mensajeSincronizacion =
        _mensajeSincronizacion.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                autenticacion.sesion,
                reintentos
            ) { sesion, _ -> sesion }
                .collectLatest { sesion ->

                    val usuario = (
                        sesion as? EstadoSesion.Autenticada
                    )?.usuario

                    _estado.value = EstadoPortal.SinAcceso

                    if (usuario == null ||
                        usuario.rol != RolUsuario.CLIENTE) {
                        return@collectLatest
                    }

                    if (usuario.clienteId == null) {
                        _estado.value = EstadoPortal.SinVinculo
                        return@collectLatest
                    }

                    _estado.value = EstadoPortal.Cargando

                    try {
                        repositorio.observarPortal(usuario).collect {
                            _estado.value = it
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        _estado.value = EstadoPortal.Error(
                            "No fue posible consultar tus pedidos."
                        )
                    }
                }
        }
    }

    fun reintentar() {
        reintentos.value++
    }

    fun sincronizarPortal() = ejecutar {
        _mensajeSincronizacion.value = null

        try {
            val usuario = (
                autenticacion.sesion.value as? EstadoSesion.Autenticada
            )?.usuario

            check(usuario?.rol == RolUsuario.PERSONAL)

            val total = repositorio.sincronizarPortal()

            _mensajeSincronizacion.value =
                "Portal sincronizado. Pedidos actualizados: $total."

        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _mensajeSincronizacion.value =
                "No fue posible sincronizar el portal. Intenta nuevamente."
        }
    }

    class Factory(
        private val autenticacion: AutenticacionRepositorio,
        private val repositorio: PortalRepositorio
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            require(modelClass == PortalViewModel::class.java)
            return PortalViewModel(
                autenticacion,
                repositorio
            ) as T
        }
    }
}
