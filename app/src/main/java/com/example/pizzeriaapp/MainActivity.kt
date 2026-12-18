package com.example.pizzeriaapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaapp.di.PizzeriaViewModelFactory
import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.repository.EstadoDatos
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.view.*
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.SesionViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PizzeriaApplication

        val sesionVM = ViewModelProvider(
            this,
            SesionViewModel.Factory(app.autenticacion)
        )[SesionViewModel::class.java]

        val vm = ViewModelProvider(
            this,
            PizzeriaViewModelFactory(app.repositorio)
        )[MainViewModel::class.java]

        setContent {

            PizzeriaAppTheme {

                val sesion by sesionVM.sesion.collectAsState()
                val acceso by sesionVM.acceso.collectAsState()

                when (val actual = sesion) {

                    EstadoSesion.Verificando -> {
                        EstructuraPantalla("Acceso") {
                            PantallaVerificando(
                                onCancelar = sesionVM::cerrarSesion
                            )
                        }
                    }

                    is EstadoSesion.SinSesion -> {
                        EstructuraPantalla("Acceso") {
                            PantallaAcceso(
                                estado = acceso,
                                mensajeSesion = actual.mensaje,
                                onCorreo = sesionVM::cambiarCorreo,
                                onClave = sesionVM::cambiarClave,
                                onIngresar = sesionVM::ingresar,
                                onRecuperar = sesionVM::recuperarContrasena
                            )
                        }
                    }

                    is EstadoSesion.Autenticada -> {

                        if (actual.usuario.rol == RolUsuario.PERSONAL) {

                            val resumen by vm.resumen.collectAsState()
                            val estadoDatos by app.repositorio.estadoDatos.collectAsState()

                            EstructuraPantalla("Inicio") {

                                if (estadoDatos != EstadoDatos.DISPONIBLE) {
                                    PantallaEstadoDatos(
                                        estado = estadoDatos,
                                        onSalir = sesionVM::cerrarSesion
                                    )
                                } else {
                                    PantallaResumen(
                                    resumen = resumen,
                                    onClientes = {
                                        startActivity(Intent(
                                            this, ClientesActivity::class.java
                                        ))
                                    },
                                    onProductos = {
                                        startActivity(Intent(
                                            this, ProductosActivity::class.java
                                        ))
                                    },
                                    onPedidos = {
                                        startActivity(Intent(
                                            this, PedidosActivity::class.java
                                        ))
                                    },
                                    onRepartidores = {
                                        startActivity(Intent(
                                            this, RepartidoresActivity::class.java
                                        ))
                                    },
                                        onCerrarSesion = sesionVM::cerrarSesion
                                    )
                                }
                            }
                        } else {

                            EstructuraPantalla("Mi cuenta") {

                                Column(
                                    Modifier.padding(24.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(16.dp)
                                ) {
                                    Text(
                                        "Cuenta de cliente",
                                        style =
                                            MaterialTheme.typography.headlineSmall
                                    )

                                    Text(actual.usuario.correo)

                                    Button(
                                        onClick = sesionVM::cerrarSesion
                                    ) {
                                        Text("Cerrar sesion")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
