package com.example.pizzeriaapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.example.pizzeriaapp.di.PizzeriaViewModelFactory
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.view.EstructuraPantalla
import com.example.pizzeriaapp.view.PantallaResumen
import com.example.pizzeriaapp.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = PizzeriaViewModelFactory(
            (application as PizzeriaApplication).repositorio
        )

        val vm = ViewModelProvider(this, factory)[
            MainViewModel::class.java
        ]

        setContent {
            PizzeriaAppTheme {
                val resumen by vm.resumen.collectAsState()

                EstructuraPantalla("Inicio") {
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
                        }
                    )
                }
            }
        }
    }
}
