package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.model.SesionUsuario
import com.example.pizzeriaapp.repository.AutenticacionRepositorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.*
import org.junit.Test

class SesionViewModelTest : EntornoViewModelTest() {

    private class RepositorioSesionPruebas :
        AutenticacionRepositorio {

        private val estado =
            MutableStateFlow<EstadoSesion>(
                EstadoSesion.SinSesion()
            )

        override val sesion = estado.asStateFlow()

        var intentos = 0
        var correoRecuperacion: String? = null

        override suspend fun iniciarSesion(
            correo: String,
            clave: String
        ) {
            intentos++

            require(
                correo == "personal@example.com" &&
                    clave == "ClaveSimulada123!"
            )

            estado.value = EstadoSesion.Autenticada(
                SesionUsuario(
                    uid = "uid-prueba",
                    correo = correo,
                    rol = RolUsuario.PERSONAL
                )
            )
        }

        override suspend fun recuperarContrasena(
            correo: String
        ) {
            correoRecuperacion = correo
        }

        override fun cerrarSesion() {
            estado.value = EstadoSesion.SinSesion()
        }
    }

    @Test
    fun rechazaFormularioIncompleto() {
        val repo = RepositorioSesionPruebas()
        val vm = controlar(SesionViewModel(repo))

        vm.ingresar()

        assertEquals(0, repo.intentos)
        assertEquals(
            "Completa el correo y la contrasena.",
            vm.acceso.value.mensaje
        )
    }

    @Test
    fun rechazaCredencialesIncorrectas() {
        val repo = RepositorioSesionPruebas()
        val vm = controlar(SesionViewModel(repo))

        vm.cambiarCorreo("personal@example.com")
        vm.cambiarClave("incorrecta")
        vm.ingresar()

        dispatcher.scheduler.runCurrent()

        assertEquals(1, repo.intentos)
        assertTrue(
            vm.sesion.value is EstadoSesion.SinSesion
        )
        assertEquals(
            "No fue posible iniciar sesion. Revisa tus credenciales.",
            vm.acceso.value.mensaje
        )
        assertFalse(vm.acceso.value.ocupado)
    }

    @Test
    fun iniciaSesionEvitaDuplicadosYCierraSesion() {
        val repo = RepositorioSesionPruebas()
        val vm = controlar(SesionViewModel(repo))

        vm.cambiarCorreo("personal@example.com")
        vm.cambiarClave("ClaveSimulada123!")

        vm.ingresar()
        vm.ingresar()

        dispatcher.scheduler.runCurrent()

        assertEquals(1, repo.intentos)

        val sesion =
            vm.sesion.value as EstadoSesion.Autenticada

        assertEquals(
            RolUsuario.PERSONAL,
            sesion.usuario.rol
        )
        assertEquals("", vm.acceso.value.clave)

        vm.cerrarSesion()

        assertTrue(
            vm.sesion.value is EstadoSesion.SinSesion
        )
        assertEquals("", vm.acceso.value.correo)
    }

    @Test
    fun solicitaRecuperacionDeContrasena() {
        val repo = RepositorioSesionPruebas()
        val vm = controlar(SesionViewModel(repo))

        vm.cambiarCorreo("personal@example.com")
        vm.recuperarContrasena()

        dispatcher.scheduler.runCurrent()

        assertEquals(
            "personal@example.com",
            repo.correoRecuperacion
        )

        assertEquals(
            "Si existe una cuenta asociada, recibiras un correo de recuperacion.",
            vm.acceso.value.mensaje
        )

        assertFalse(vm.acceso.value.ocupado)
    }
}
