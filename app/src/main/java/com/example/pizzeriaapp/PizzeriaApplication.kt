package com.example.pizzeriaapp

import android.app.Application
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal

open class PizzeriaApplication : Application() {

    open val repositorio: PizzeriaRepositorioLocal by lazy {
        PizzeriaRepositorioLocal()
    }
}
