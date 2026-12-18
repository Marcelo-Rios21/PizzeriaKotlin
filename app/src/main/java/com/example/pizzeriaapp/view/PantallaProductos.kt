package com.example.pizzeriaapp.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Modifier
import com.example.pizzeriaapp.viewmodel.EstadoProducto
import com.example.pizzeriaapp.model.Producto
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

@Composable
fun PantallaProductos(
    estado: EstadoProducto,
    productos: List<Producto>,
    habilitado: Boolean,
    onNombreChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onCategoriaChange: (String) -> Unit,
    onTamanoChange: (String) -> Unit,
    onIngredientesChange: (String) -> Unit,
    onEditar: (Producto) -> Unit,
    onEliminar: (Int) -> Unit,
    onCancelarEdicion: () -> Unit,
    onRegistrar: () -> Unit
) {
    val desplazamiento = rememberScrollState()

    LaunchedEffect(estado.idEdicion) {
        if (estado.idEdicion != null) {
            desplazamiento.animateScrollTo(0)
        }
    }

    var pendiente by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    ContenidoPantalla(desplazamiento = desplazamiento) {
        Text(
            text = if (estado.idEdicion == null)
                "Registrar producto" else "Editar producto",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = estado.nombre,
            onValueChange = onNombreChange,
            label = { Text("Nombre del producto") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.precio,
            onValueChange = onPrecioChange,
            label = { Text("Precio en CLP") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.categoria,
            onValueChange = onCategoriaChange,
            label = { Text("Categoria") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.tamano,
            onValueChange = onTamanoChange,
            label = { Text("Tamano") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.ingredientes,
            onValueChange = onIngredientesChange,
            label = { Text("Ingredientes") },
            supportingText = { Text("Ejemplo: Queso:2, Tomate:1") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = habilitado,
            onClick = onRegistrar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (estado.idEdicion == null)
                "Registrar producto"
            else "Guardar cambios")
        }

        if (estado.idEdicion != null) {
            Text("Editando registro #${estado.idEdicion}")

            OutlinedButton(
                onClick = onCancelarEdicion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar edicion")
            }
        }

        MensajePantalla(estado.mensaje)

        Text(
            "Catalogo de productos",
            style = MaterialTheme.typography.titleLarge
        )

        val (consulta, descendente) = FiltroCatalogo()

        val categoria = FiltroCategoria(
            productos.map { it.categoria }.distinct().sorted()
        )

        val filtrados = productos.filter {
            (categoria.isEmpty() || it.categoria == categoria) &&
                listOf(it.nombre, it.categoria, it.tamano)
                    .plus(it.ingredientes.keys)
                    .any { valor ->
                        valor.contains(consulta, ignoreCase = true)
                    }
        }.sortedBy { it.nombre.lowercase() }

        val visibles = if (descendente) filtrados.reversed() else filtrados

        productos.firstOrNull { it.id == pendiente }?.let { producto ->
            ConfirmarEliminacion(
                nombre = producto.nombre,
                cancelar = { pendiente = null },
                confirmar = {
                    pendiente = null
                    onEliminar(producto.id)
                }
            )
        }

        if (visibles.isEmpty()) {
            Text(if (productos.isEmpty()) "No hay productos registrados."
                else "No hay coincidencias.")
        }

        visibles.forEach { producto ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("#${producto.id} - ${producto.nombre}")
                    Text("${producto.precio} CLP")
                    Text("Categoria: ${producto.categoria}")
                    Text("Tamano: ${producto.tamano}")

                    if (producto.ingredientes.isNotEmpty()) {
                        Text(producto.ingredientes.entries.joinToString(", ") {
                            "${it.key}: ${it.value}"
                        })
                    }

                    AccionesCatalogo(
                        editar = { onEditar(producto) },
                        eliminar = { pendiente = producto.id }
                    )
                }
            }
        }
    }
}
