package com.example.pizzeriaapp.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal
import com.example.pizzeriaapp.viewmodel.*

class PizzeriaViewModelFactory(
    private val repositorio: PizzeriaRepositorioLocal
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: CreationExtras
    ): T {

        val viewModel = when (modelClass) {
            MainViewModel::class.java ->
                MainViewModel(repositorio)

            RegistroViewModel::class.java ->
                RegistroViewModel(
                    repositorio,
                    extras.createSavedStateHandle()
                )

            ConsultaViewModel::class.java ->
                ConsultaViewModel(
                    repositorio,
                    extras.createSavedStateHandle()
                )

            PedidosViewModel::class.java ->
                PedidosViewModel(
                    repositorio,
                    repositorio,
                    repositorio,
                    extras.createSavedStateHandle()
                )

            RepartidoresViewModel::class.java ->
                RepartidoresViewModel(
                    repositorio,
                    repositorio,
                    extras.createSavedStateHandle()
                )

            else -> throw IllegalArgumentException(
                "ViewModel desconocido: ${modelClass.name}"
            )
        }

        return viewModel as T
    }
}
