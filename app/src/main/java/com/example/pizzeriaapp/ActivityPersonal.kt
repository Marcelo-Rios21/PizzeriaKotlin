package com.example.pizzeriaapp

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.view.PantallaVerificando
import com.example.pizzeriaapp.view.PantallaEstadoDatos
import com.example.pizzeriaapp.repository.EstadoDatos

abstract class ActivityPersonal : ComponentActivity() {

    @Composable
    protected fun ContenidoPersonal(
        contenido: @Composable () -> Unit
    ) {
        val autenticacion =
            (application as PizzeriaApplication).autenticacion

        val sesion by autenticacion.sesion.collectAsState()

        PizzeriaAppTheme {

            when (val actual = sesion) {

                EstadoSesion.Verificando -> {
                    PantallaVerificando(
                        onCancelar = autenticacion::cerrarSesion
                    )
                }

                is EstadoSesion.Autenticada -> {
                    if (actual.usuario.rol == RolUsuario.PERSONAL) {
                        val repo =
                            (application as PizzeriaApplication).repositorio

                        val estadoDatos by
                            repo.estadoDatos.collectAsState()

                        if (estadoDatos == EstadoDatos.DISPONIBLE) {
                            contenido()
                        } else {
                            PantallaEstadoDatos(
                                estado = estadoDatos,
                                onSalir = autenticacion::cerrarSesion
                            )
                        }
                    } else {
                        RedirigirAlInicio()
                    }
                }

                is EstadoSesion.SinSesion -> {
                    RedirigirAlInicio()
                }
            }
        }
    }

    @Composable
    private fun RedirigirAlInicio() {
        LaunchedEffect(Unit) {
            startActivity(
                Intent(
                    this@ActivityPersonal,
                    MainActivity::class.java
                ).addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            )
            finish()
        }
    }
}
