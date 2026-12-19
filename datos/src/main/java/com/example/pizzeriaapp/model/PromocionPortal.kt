package com.example.pizzeriaapp.model

data class PromocionPortal(
    val id: String,
    val titulo: String,
    val mensaje: String,
    val inicioMillis: Long,
    val finMillis: Long,
    val activa: Boolean = true
) {
    init {
        require(id.isNotBlank())
        require(titulo.isNotBlank() && titulo.length <= 80) {
            "Ingresa un titulo de hasta 80 caracteres."
        }
        require(mensaje.isNotBlank() && mensaje.length <= 300) {
            "Ingresa un mensaje de hasta 300 caracteres."
        }
        require(finMillis > inicioMillis) {
            "El periodo de vigencia no es valido."
        }
    }

    fun vigente(ahora: Long): Boolean =
        activa && ahora >= inicioMillis && ahora < finMillis

    companion object {
        fun crear(
            id: String,
            titulo: String,
            mensaje: String,
            dias: Int,
            ahora: Long = System.currentTimeMillis()
        ): PromocionPortal {
            require(dias in 1..30) {
                "La vigencia debe estar entre 1 y 30 dias."
            }

            return PromocionPortal(
                id = id,
                titulo = titulo.trim(),
                mensaje = mensaje.trim(),
                inicioMillis = ahora,
                finMillis = ahora + dias * 86400000L
            )
        }
    }
}
