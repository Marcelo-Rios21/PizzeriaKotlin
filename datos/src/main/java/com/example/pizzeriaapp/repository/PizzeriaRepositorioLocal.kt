package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.local.RegistroPizzeria
import com.example.pizzeriaapp.model.Cliente
import com.example.pizzeriaapp.model.Pedido
import com.example.pizzeriaapp.model.Producto
import com.example.pizzeriaapp.model.ResumenPizzeria
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PizzeriaRepositorioLocal :
    ResumenRepositorio,
    RegistroRepositorio,
    ProductoRepositorio {

    private val registro = RegistroPizzeria()
    private val bloqueo = Any()

    private val _resumen = MutableStateFlow(
        registro.resumen()
    )

    override val resumen: StateFlow<ResumenPizzeria> =
        _resumen.asStateFlow()

    override fun registrarCliente(cliente: Cliente) {
        synchronized(bloqueo) {
            registro.registrarCliente(cliente)
            actualizarResumen()
        }
    }

    override fun registrarProducto(producto: Producto) {
        synchronized(bloqueo) {
            registro.registrarProducto(producto)
        }
    }

    override fun registrarPedido(fecha: LocalDate): Pedido {
        return synchronized(bloqueo) {
            val pedido = registro.registrarPedido(fecha)
            actualizarResumen()
            pedido
        }
    }

    private fun actualizarResumen() {
        _resumen.value = registro.resumen()
    }
}
