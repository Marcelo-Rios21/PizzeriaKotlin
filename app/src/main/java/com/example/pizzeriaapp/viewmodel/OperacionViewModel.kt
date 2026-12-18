package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

abstract class OperacionViewModel : ViewModel() {

    private val _ocupado =
        MutableStateFlow(false)

    val ocupado = _ocupado.asStateFlow()

    protected fun ejecutar(
        operacion: suspend () -> Unit
    ) {
        if (_ocupado.value) return

        _ocupado.value = true

        viewModelScope.launch {
            try {
                operacion()
            } finally {
                _ocupado.value = false
            }
        }
    }
}
