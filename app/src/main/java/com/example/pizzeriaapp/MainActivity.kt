package com.example.pizzeriaapp

import android.content.Intent
import android.os.Bundle
import android.Manifest
import android.os.Build
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.pizzeriaapp.avisos.*
import com.example.pizzeriaapp.repository.EstadoPortal
import com.example.pizzeriaapp.repository.EstadoPromociones
import com.example.pizzeriaapp.viewmodel.PromocionesViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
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
import com.example.pizzeriaapp.viewmodel.PortalViewModel

class MainActivity : ComponentActivity() {

    private var permisoAvisos by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        permisoAvisos = GestorAvisos.permitido(this)
    }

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

        val portalVM = ViewModelProvider(
            this,
            PortalViewModel.Factory(
                app.autenticacion,
                app.repositorio
            )
        )[PortalViewModel::class.java]

        val promocionesVM = ViewModelProvider(
            this,
            PromocionesViewModel.Factory(
                app.autenticacion,
                app.repositorio,
                soloCliente = true
            )
        )[PromocionesViewModel::class.java]

        val solicitarPermisoAvisos = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) {
            permisoAvisos = GestorAvisos.permitido(this)
        }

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
                            val portalOcupado by portalVM.ocupado.collectAsState()

                            val mensajePortal by
                                portalVM.mensajeSincronizacion.collectAsState()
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
                                        onCerrarSesion = sesionVM::cerrarSesion,
                                        onSincronizarPortal = portalVM::sincronizarPortal,
                                        onPromociones = {
                                            startActivity(Intent(
                                                this,
                                                PromocionesActivity::class.java
                                            ))
                                        },
                                        portalOcupado = portalOcupado,
                                        mensajePortal = mensajePortal
                                    )
                                }
                            }
                        } else {

                            val estadoPortal by
                                portalVM.estado.collectAsState()

                            val estadoPromociones by
                                promocionesVM.estado.collectAsState()

                            val bandeja by
                                app.gestorAvisos.bandeja.collectAsState()

                            val usuario = actual.usuario

                            LaunchedEffect(
                                usuario.uid,
                                usuario.clienteId
                            ) {
                                if (
                                    app.habilitarAvisos &&
                                    usuario.clienteId != null &&
                                    !permisoAvisos &&
                                    Build.VERSION.SDK_INT >=
                                        Build.VERSION_CODES.TIRAMISU &&
                                    app.gestorAvisos.marcarSolicitudInicial()
                                ) {
                                    solicitarPermisoAvisos.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            }

                            LaunchedEffect(
                                usuario.uid,
                                usuario.clienteId
                            ) {
                                if (
                                    app.habilitarAvisos &&
                                    usuario.clienteId != null
                                ) {
                                    lifecycle.repeatOnLifecycle(
                                        Lifecycle.State.STARTED
                                    ) {
                                        val reloj = flow {
                                            while (true) {
                                                emit(
                                                    System.currentTimeMillis()
                                                )
                                                delay(30000L)
                                            }
                                        }

                                        combine(
                                            portalVM.estado,
                                            promocionesVM.estado,
                                            reloj
                                        ) { portal, promociones, ahora ->

                                            Triple(
                                                portal,
                                                promociones,
                                                ahora
                                            )
                                        }.collect { (portal, promociones, ahora) ->

                                            val pedidos = (
                                                portal as? EstadoPortal.Disponible
                                            )?.takeIf {
                                                it.uid == usuario.uid &&
                                                    it.clienteId == usuario.clienteId
                                            }?.pedidos

                                            val ofertas = (
                                                promociones as?
                                                    EstadoPromociones.Disponible
                                            )?.takeIf {
                                                it.uid == usuario.uid
                                            }?.promociones

                                            app.gestorAvisos.procesar(
                                                usuario,
                                                pedidos,
                                                ofertas,
                                                ahora
                                            )
                                        }
                                    }
                                }
                            }

                            EstructuraPantalla("Mi cuenta") {
                                PantallaPortalCliente(
                                    usuario = actual.usuario,
                                    estado = estadoPortal,
                                    onCerrarSesion = sesionVM::cerrarSesion,
                                    onReintentar = portalVM::reintentar,
                                    promociones = estadoPromociones,
                                    avisos = if (
                                        bandeja.cuenta == claveCuenta(usuario)
                                    ) bandeja.avisos else emptyList(),
                                    notificacionesHabilitadas =
                                        !app.habilitarAvisos || permisoAvisos,
                                    onConfigurarAvisos = {
                                        startActivity(
                                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
} else {
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        android.net.Uri.fromParts("package", packageName, null)
    )
}
                                        )
                                    },
                                    onReintentarPromociones =
                                        promocionesVM::reintentar
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
