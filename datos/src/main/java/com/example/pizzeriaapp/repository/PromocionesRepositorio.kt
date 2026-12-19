package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.PromocionPortal
import com.example.pizzeriaapp.model.SesionUsuario
import kotlinx.coroutines.flow.Flow

sealed interface EstadoPromociones {
    data object SinAcceso : EstadoPromociones
    data object Cargando : EstadoPromociones

    data class Disponible(
        val uid: String,
        val promociones: List<PromocionPortal>
    ) : EstadoPromociones

    data class Error(val mensaje: String) : EstadoPromociones
}

interface PromocionesRepositorio {

    fun observarPromociones(
        usuario: SesionUsuario
    ): Flow<EstadoPromociones>

    suspend fun publicarPromocion(
        titulo: String,
        mensaje: String,
        dias: Int
    )

    suspend fun desactivarPromocion(id: String)
}
