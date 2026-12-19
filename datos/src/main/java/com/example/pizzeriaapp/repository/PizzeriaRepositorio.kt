package com.example.pizzeriaapp.repository

import kotlinx.coroutines.flow.StateFlow

enum class EstadoDatos {
    SIN_ACCESO,
    CARGANDO,
    DISPONIBLE,
    ERROR
}

interface PizzeriaRepositorio :
    RegistroRepositorio,
    ProductoRepositorio,
    PedidoRepositorio,
    RepartidorRepositorio,
    ResumenRepositorio,
    PortalRepositorio,
    PromocionesRepositorio {

    val estadoDatos: StateFlow<EstadoDatos>
}
