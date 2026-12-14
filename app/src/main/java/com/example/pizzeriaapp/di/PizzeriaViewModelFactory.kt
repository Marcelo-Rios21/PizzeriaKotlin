package com.example.pizzeriaapp.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.ProcesamientoPizzeria
import com.example.pizzeriaapp.viewmodel.RegistroViewModel
import com.example.pizzeriaapp.viewmodel.PedidosViewModel

class PizzeriaViewModelFactory(
    private val repositorio: PizzeriaRepositorioLocal
) : ViewModelProvider.Factory {

    private val procesamiento by lazy {
        ProcesamientoPizzeria()
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: CreationExtras
    ): T {

        val viewModel = when (modelClass) {

            MainViewModel::class.java ->
                MainViewModel(
                    repositorio,
                    procesamiento
                )

            RegistroViewModel::class.java ->
                RegistroViewModel(
                    repositorio,
                    procesamiento,
                    extras.createSavedStateHandle()
                )

            PedidosViewModel::class.java ->
                PedidosViewModel(
                    repositorio,
                    repositorio,
                    repositorio,
                    procesamiento,
                    extras.createSavedStateHandle()
                )

            ConsultaViewModel::class.java ->
                ConsultaViewModel(
                    repositorio,
                    procesamiento,
                    extras.createSavedStateHandle()
                )

            else -> throw IllegalArgumentException(
                "ViewModel desconocido: ${modelClass.name}"
            )
        }

        return viewModel as T
    }
}
