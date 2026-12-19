package com.example.pizzeriaapp.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstructuraPantalla(
    titulo: String,
    volver: (() -> Unit)? = null,
    contenido: @Composable () -> Unit
) {
    val estadoVisible = remember {
        MutableTransitionState(false).apply {
            targetState = true
        }
    }

    var saliendo by remember { mutableStateOf(false) }
    val volverActual by rememberUpdatedState(volver)

    val solicitarVolver: () -> Unit = {
        if (!saliendo && volverActual != null) {
            saliendo = true
            estadoVisible.targetState = false
        }
    }

    BackHandler(enabled = volver != null) {
        solicitarVolver()
    }

    LaunchedEffect(saliendo) {
        if (saliendo) {
            snapshotFlow {
                estadoVisible.isIdle && !estadoVisible.currentState
            }.first { it }

            volverActual?.invoke()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PizzeriaApp - $titulo") },
                navigationIcon = {
                    if (volver != null) {
                        TextButton(
                            onClick = solicitarVolver,
                            enabled = !saliendo
                        ) {
                            Text("Volver")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            Modifier.fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            AnimatedVisibility(
                visibleState = estadoVisible,
                enter = fadeIn(tween(350)),
                exit = fadeOut(tween(250))
            ) {
                contenido()
            }
        }
    }
}