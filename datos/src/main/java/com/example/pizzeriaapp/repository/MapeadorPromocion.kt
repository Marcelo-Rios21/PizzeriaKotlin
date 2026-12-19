package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.PromocionPortal

internal object MapeadorPromocion {

    fun documento(promocion: PromocionPortal): Map<String, Any> = mapOf(
        "id" to promocion.id,
        "titulo" to promocion.titulo,
        "mensaje" to promocion.mensaje,
        "inicioMillis" to promocion.inicioMillis,
        "finMillis" to promocion.finMillis,
        "activa" to promocion.activa
    )

    fun promocion(datos: Map<String, Any?>): PromocionPortal =
        PromocionPortal(
            id = requireNotNull(datos["id"] as? String),
            titulo = requireNotNull(datos["titulo"] as? String),
            mensaje = requireNotNull(datos["mensaje"] as? String),
            inicioMillis = requireNotNull(
                datos["inicioMillis"] as? Number
            ).toLong(),
            finMillis = requireNotNull(
                datos["finMillis"] as? Number
            ).toLong(),
            activa = requireNotNull(datos["activa"] as? Boolean)
        )
}
