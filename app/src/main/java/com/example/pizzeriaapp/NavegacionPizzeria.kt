package com.example.pizzeriaapp

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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
    viewModel: ResumenViewModel,
    totalEjemplo: Int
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

    val mensaje by viewModel.mensaje.observeAsState()
    val progreso by viewModel.progreso.observeAsState()

    val procesando = progreso != null

    var ultimoTextoProgreso by remember {
        mutableStateOf("Cargando datos...")
    }

    LaunchedEffect(progreso) {
        progreso?.let {
            ultimoTextoProgreso = it
        }
    }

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
        menuAbierto = false
        destino = PantallaPizzeria.INICIO.name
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
                                        menuAbierto = false
                                        destino = pantalla.name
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
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = visibilidad,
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
                                    viewModel = viewModel,
                                    totalEjemplo = totalEjemplo
                                )

                            PantallaPizzeria.CLIENTES ->
                                PantallaClientes(viewModel, habilitado = !procesando)

                            PantallaPizzeria.PRODUCTOS ->
                                PantallaProductos(viewModel, habilitado = !procesando)

                            PantallaPizzeria.PEDIDOS ->
                                PantallaPedidos(viewModel, habilitado = !procesando)
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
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

            mensaje?.let {
                Text(
                    text = it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
