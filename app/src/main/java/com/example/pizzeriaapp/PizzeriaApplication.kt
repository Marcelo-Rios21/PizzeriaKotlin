package com.example.pizzeriaapp

import android.app.Application
import com.example.pizzeriaapp.avisos.GestorAvisos
import com.example.pizzeriaapp.repository.PizzeriaRepositorio
import com.example.pizzeriaapp.repository.PizzeriaRepositorioFirebase
import com.example.pizzeriaapp.repository.AutenticacionRepositorio
import com.example.pizzeriaapp.repository.AutenticacionFirebaseRepositorio

open class PizzeriaApplication : Application() {

    open val autenticacion: AutenticacionRepositorio by lazy {
        AutenticacionFirebaseRepositorio()
    }

    open val repositorio: PizzeriaRepositorio by lazy {
        PizzeriaRepositorioFirebase(autenticacion)
    }

    open val habilitarAvisos: Boolean
        get() = true

    val gestorAvisos: GestorAvisos by lazy {
        GestorAvisos(this, autenticacion)
    }

    override fun onCreate() {
        super.onCreate()

        if (habilitarAvisos) {
            gestorAvisos.iniciar()
        }
    }
}
