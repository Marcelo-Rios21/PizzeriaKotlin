package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.ViewModel
import com.example.pizzeriaapp.repository.ResumenRepositorio

class MainViewModel(
    repositorio: ResumenRepositorio
) : ViewModel() {

    val resumen = repositorio.resumen
}
