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
    if (mensaje != null) {
        Text(
            text = mensaje,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
