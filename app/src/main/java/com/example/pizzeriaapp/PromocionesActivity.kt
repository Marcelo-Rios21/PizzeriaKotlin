package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaapp.view.*
import com.example.pizzeriaapp.viewmodel.PromocionesViewModel

class PromocionesActivity : ActivityPersonal() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PizzeriaApplication

        val vm = ViewModelProvider(
            this,
            PromocionesViewModel.Factory(
                app.autenticacion, app.repositorio
            )
        )[PromocionesViewModel::class.java]

        setContent {
            ContenidoPersonal {
                val estado by vm.estado.collectAsState()
                val formulario by vm.formulario.collectAsState()
                val ocupado by vm.ocupado.collectAsState()
                val mensaje by vm.mensaje.collectAsState()

                OperacionEnCurso(ocupado)

                EstructuraPantalla(
                    titulo = "Promociones",
                    volver = { finish() }
                ) {
                    PantallaPromociones(
                        estado = estado,
                        formulario = formulario,
                        ocupado = ocupado,
                        mensaje = mensaje,
                        onTitulo = vm::cambiarTitulo,
                        onMensaje = vm::cambiarMensaje,
                        onDias = vm::cambiarDias,
                        onPublicar = vm::publicar,
                        onDesactivar = vm::desactivar,
                        onReintentar = vm::reintentar
                    )
                }
            }
        }
    }
}
