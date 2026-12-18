package com.example.pizzeriaapp.model

class Cliente(
    nombre: String,
    val direccion: String,
    telefono: String,
    val correo: String,
    val id: Int = 0,
    val preferenciasCompra: String = ""
) : Usuario(nombre, telefono) {

    init {
        require(
            listOf(nombre, direccion, telefono, correo)
                .none { it.isBlank() }
        ) {
            "Completa todos los datos del cliente."
        }
    }

    val telefono: String
        get() = contacto

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Cliente) return false

        return id == other.id &&
            nombre == other.nombre &&
            correo == other.correo &&
            direccion == other.direccion &&
            telefono == other.telefono &&
            preferenciasCompra == other.preferenciasCompra
    }

    override fun hashCode(): Int {
        var resultado = nombre.hashCode()
        resultado = 31 * resultado + correo.hashCode()
        resultado = 31 * resultado + id
        resultado = 31 * resultado + direccion.hashCode()
        resultado = 31 * resultado + telefono.hashCode()
        resultado = 31 * resultado + preferenciasCompra.hashCode()
        return resultado
    }

    operator fun component1(): String = nombre

    operator fun component2(): String = correo

    operator fun component3(): String = telefono

    override fun mostrarContacto(): String {
        return "$nombre - Telefono: $telefono - Correo: $correo"
    }

    fun conId(nuevoId: Int): Cliente = Cliente(
        nombre = nombre,
        direccion = direccion,
        telefono = telefono,
        correo = correo,
        id = nuevoId,
        preferenciasCompra = preferenciasCompra
    )
}
