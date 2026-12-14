package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaapp.di.PizzeriaViewModelFactory
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.view.NavegacionPizzeria
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.RegistroViewModel
import com.example.pizzeriaapp.viewmodel.PedidosViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repositorio =
            (application as PizzeriaApplication).repositorio

        val factory =
            PizzeriaViewModelFactory(repositorio)
        val proveedor = ViewModelProvider(this, factory)

        val mainViewModel =
            proveedor[MainViewModel::class.java]

        val registroViewModel =
            proveedor[RegistroViewModel::class.java]

        val consultaViewModel =
            proveedor[ConsultaViewModel::class.java]

        val pedidosViewModel =
            proveedor[PedidosViewModel::class.java]

        setContent {
            PizzeriaAppTheme {
                NavegacionPizzeria(
                    mainViewModel = mainViewModel,
                    registroViewModel = registroViewModel,
                    consultaViewModel = consultaViewModel,
                    pedidosViewModel = pedidosViewModel
                )
            }
        }
    }
}
