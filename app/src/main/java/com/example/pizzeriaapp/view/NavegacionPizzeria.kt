package com.example.pizzeriaapp.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.model.ResumenPizzeria
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.EstadoCliente
import com.example.pizzeriaapp.viewmodel.EstadoProducto
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.RegistroViewModel
import com.example.pizzeriaapp.viewmodel.PedidosViewModel
import kotlinx.coroutines.flow.first

private enum class PantallaPizzeria(
    val titulo: String,
    val icono: Int
) {
    INICIO("Inicio", R.drawable.ic_inicio),
    CLIENTES("Clientes", R.drawable.ic_clientes),
    PRODUCTOS("Productos", R.drawable.ic_productos),
    PEDIDOS("Pedidos", R.drawable.ic_pedidos)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavegacionPizzeria(
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    consultaViewModel: ConsultaViewModel,
    pedidosViewModel: PedidosViewModel
) {
    var destino by rememberSaveable {
        mutableStateOf(PantallaPizzeria.INICIO.name)
    }

    var pantallaActual by remember {
        mutableStateOf(destino)
    }

    var menuAbierto by remember {
        mutableStateOf(false)
    }

    val estadosPantallas = rememberSaveableStateHolder()

    val visibilidad = remember {
        MutableTransitionState(false)
    }

    // Estados observables de cada ViewModel.

    val resumen by mainViewModel.resumen.observeAsState(
        ResumenPizzeria(0, 0, null)
    )

    val mensajeInicio by mainViewModel.mensaje.observeAsState()

    val cliente by registroViewModel.cliente.observeAsState(
        EstadoCliente()
    )

    val mensajePedido by
        pedidosViewModel.mensajePedido.observeAsState()

    val seleccionPedido by
        pedidosViewModel.seleccionPedido.observeAsState(
            com.example.pizzeriaapp.viewmodel.EstadoSeleccionPedido()
        )

    val clientesRegistrados by
        pedidosViewModel.clientesRegistrados.collectAsState()

    val productosRegistrados by
        pedidosViewModel.productosRegistrados.collectAsState()

    val producto by consultaViewModel.producto.observeAsState(
        EstadoProducto()
    )

    val progreso by mainViewModel.progreso.observeAsState()

    val procesando = progreso != null

    val registrosHabilitados =
        !procesando && destino == pantallaActual

    var ultimoTextoProgreso by remember {
        mutableStateOf("Cargando datos...")
    }

    // Limpieza de mensajes al abandonar una pantalla.

    fun limpiarMensaje(pantalla: PantallaPizzeria) {
        when (pantalla) {
            PantallaPizzeria.INICIO ->
                mainViewModel.limpiarMensaje()

            PantallaPizzeria.CLIENTES ->
                registroViewModel.limpiarMensajeCliente()

            PantallaPizzeria.PRODUCTOS ->
                consultaViewModel.limpiarMensaje()

            PantallaPizzeria.PEDIDOS ->
                pedidosViewModel.limpiarMensajePedido()
        }
    }

    fun navegar(pantalla: PantallaPizzeria) {
        menuAbierto = false

        if (destino == pantalla.name) {
            return
        }

        limpiarMensaje(
            PantallaPizzeria.valueOf(destino)
        )

        destino = pantalla.name
    }

    // Impide solicitudes desde una vista que esta saliendo.

    fun puedeRegistrar(pantalla: PantallaPizzeria): Boolean {
        return !procesando &&
            destino == pantalla.name &&
            pantallaActual == pantalla.name
    }

    LaunchedEffect(Unit) {
        if (destino != PantallaPizzeria.INICIO.name) {
            mainViewModel.limpiarMensaje()
        }
    }

    LaunchedEffect(progreso) {
        progreso?.let {
            ultimoTextoProgreso = it
        }
    }

    // Conservacion de las transiciones Fade In y Fade Out.

    LaunchedEffect(destino) {
        if (destino != pantallaActual) {
            visibilidad.targetState = false

            snapshotFlow {
                visibilidad.isIdle &&
                    !visibilidad.currentState
            }.first { it }

            pantallaActual = destino
        }

        visibilidad.targetState = true
    }

    BackHandler(
        enabled = destino != PantallaPizzeria.INICIO.name ||
            pantallaActual != PantallaPizzeria.INICIO.name
    ) {
        navegar(PantallaPizzeria.INICIO)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "PizzeriaApp - " +
                            PantallaPizzeria.valueOf(
                                pantallaActual
                            ).titulo
                    )
                },
                navigationIcon = {
                    Box {
                        IconButton(
                            onClick = { menuAbierto = true }
                        ) {
                            Icon(
                                painter = painterResource(
                                    R.drawable.ic_menu
                                ),
                                contentDescription =
                                    "Abrir menú de navegación"
                            )
                        }

                        DropdownMenu(
                            expanded = menuAbierto,
                            onDismissRequest = {
                                menuAbierto = false
                            }
                        ) {
                            PantallaPizzeria.entries.forEach { pantalla ->
                                DropdownMenuItem(
                                    text = {
                                        Text(pantalla.titulo)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(
                                                pantalla.icono
                                            ),
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        navegar(pantalla)
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                TransicionPantalla(
                    visibleState = visibilidad,
                    modifier = Modifier.fillMaxSize()
                ) {
                    estadosPantallas.SaveableStateProvider(
                        key = pantallaActual
                    ) {
                        when (
                            PantallaPizzeria.valueOf(pantallaActual)
                        ) {
                            PantallaPizzeria.INICIO ->
                                PantallaResumen(
                                    resumen = resumen,
                                    mensaje = mensajeInicio
                                )

                            PantallaPizzeria.CLIENTES ->
                                PantallaClientes(
                                    estado = cliente,
                                    habilitado = registrosHabilitados,
                                    onNombreChange =
                                        registroViewModel::cambiarNombre,
                                    onDireccionChange =
                                        registroViewModel::cambiarDireccion,
                                    onTelefonoChange =
                                        registroViewModel::cambiarTelefono,
                                    onCorreoChange =
                                        registroViewModel::cambiarCorreo,
                                    onRegistrar = {
                                        if (puedeRegistrar(PantallaPizzeria.CLIENTES)) {
                                            registroViewModel.registrarCliente()
                                        }
                                    }
                                )

                            PantallaPizzeria.PRODUCTOS ->
                                PantallaProductos(
                                    estado = producto,
                                    habilitado = registrosHabilitados,
                                    onNombreChange =
                                        consultaViewModel::cambiarNombre,
                                    onPrecioChange =
                                        consultaViewModel::cambiarPrecio,
                                    onRegistrar = {
                                        if (puedeRegistrar(PantallaPizzeria.PRODUCTOS)) {
                                            consultaViewModel.registrarProducto()
                                        }
                                    }
                                )

                            PantallaPizzeria.PEDIDOS ->
                                PantallaPedidos(
                                    clientes = clientesRegistrados,
                                    productos = productosRegistrados,
                                    seleccion = seleccionPedido,
                                    mensaje = mensajePedido,
                                    habilitado = registrosHabilitados,
                                    onSeleccionarCliente =
                                        pedidosViewModel::seleccionarCliente,
                                    onAgregarProducto =
                                        pedidosViewModel::agregarProducto,
                                    onQuitarProducto =
                                        pedidosViewModel::quitarProducto,
                                    onNotasChange =
                                        pedidosViewModel::cambiarNotas,
                                    onRegistrar = {
                                        if (puedeRegistrar(PantallaPizzeria.PEDIDOS)) {
                                            pedidosViewModel.registrarPedido()
                                        }
                                    }
                                )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = procesando,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 3.dp
                    )

                    Text(
                        text = progreso ?: ultimoTextoProgreso,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun TransicionPantalla(
    visibleState: MutableTransitionState<Boolean>,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 350
            )
        ),
        exit = fadeOut(
            animationSpec = tween(
                durationMillis = 250
            )
        ),
        content = content
    )
}
