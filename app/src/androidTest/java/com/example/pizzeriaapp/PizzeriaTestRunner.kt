package com.example.pizzeriaapp

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import com.example.pizzeriaapp.repository.PizzeriaRepositorioLocal

class PizzeriaApplicationPruebas : PizzeriaApplication() {

    override val habilitarAvisos: Boolean
        get() = false

    override val autenticacion = AutenticacionPruebas()

    private var repositorioPruebas =
        PizzeriaRepositorioLocal()

    override val repositorio: PizzeriaRepositorioLocal
        get() = repositorioPruebas

    fun reiniciarRepositorio() {
        autenticacion.autorizarPersonal()
        repositorioPruebas = PizzeriaRepositorioLocal()
    }
}

class PizzeriaTestRunner : AndroidJUnitRunner() {

    override fun newApplication(
        cl: ClassLoader?,
        className: String?,
        context: Context?
    ): Application =
        super.newApplication(
            cl,
            PizzeriaApplicationPruebas::class.java.name,
            context
        )
}
