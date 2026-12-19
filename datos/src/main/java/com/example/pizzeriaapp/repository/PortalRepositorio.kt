package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.PedidoPortal
import com.example.pizzeriaapp.model.SesionUsuario
import kotlinx.coroutines.flow.Flow

sealed interface EstadoPortal {

    data object SinAcceso : EstadoPortal

    data object SinVinculo : EstadoPortal

    data object Cargando : EstadoPortal

    data class Disponible(
        val uid: String,
        val clienteId: Int,
        val pedidos: List<PedidoPortal>
    ) : EstadoPortal

    data class Error(
        val mensaje: String
    ) : EstadoPortal
}

interface PortalRepositorio {

    fun observarPortal(
        usuario: SesionUsuario
    ): Flow<EstadoPortal>

    suspend fun sincronizarPortal(): Int
}
