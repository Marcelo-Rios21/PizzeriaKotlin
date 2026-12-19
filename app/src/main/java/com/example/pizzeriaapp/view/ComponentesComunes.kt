package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ContenidoPantalla(
    modifier: Modifier = Modifier,
    desplazamiento: ScrollState = rememberScrollState(),
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(desplazamiento)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = contenido
    )
}

@Composable
internal fun MensajePantalla(mensaje: String?) {
    val ultimoMensaje = remember {
        mutableStateOf(mensaje.orEmpty())
    }

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            ultimoMensaje.value = mensaje
        }
    }

    AnimatedVisibility(
        visible = mensaje != null,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200))
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth()
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Text(
                text = mensaje ?: ultimoMensaje.value,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
