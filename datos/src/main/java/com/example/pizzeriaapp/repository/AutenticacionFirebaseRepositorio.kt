package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.model.SesionUsuario
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class AutenticacionFirebaseRepositorio(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore =
        ConexionFirestore.instancia
) : AutenticacionRepositorio {

    private val _sesion = MutableStateFlow<EstadoSesion>(
        EstadoSesion.Verificando
    )

    override val sesion = _sesion.asStateFlow()

    private var observadorPerfil: ListenerRegistration? = null
    private var mensajeSalida: String? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            observadorPerfil?.remove()
            observadorPerfil = null

            val usuario = firebaseAuth.currentUser

            if (usuario == null) {
                _sesion.value = EstadoSesion.SinSesion(
                    mensajeSalida
                )
            } else {
                _sesion.value = EstadoSesion.Verificando
                verificarPerfil(usuario.uid)
            }
        }
    }

    private fun verificarPerfil(uid: String) {
        observadorPerfil = firestore
            .collection("usuarios")
            .document(uid)
            .addSnapshotListener(
                MetadataChanges.INCLUDE
            ) { documento, error ->

                if (auth.currentUser?.uid != uid) {
                    return@addSnapshotListener
                }

                if (error != null) {
                    finalizarSesion(
                        "No se pudo verificar tu autorizacion."
                    )
                    return@addSnapshotListener
                }

                if (documento == null) {
                    return@addSnapshotListener
                }

                if (documento.metadata.isFromCache) {
                    _sesion.value = EstadoSesion.Verificando
                    return@addSnapshotListener
                }

                val rol = when (documento.getString("rol")) {
                    "PERSONAL" -> RolUsuario.PERSONAL
                    "CLIENTE" -> RolUsuario.CLIENTE
                    else -> null
                }

                if (!documento.exists() ||
                    documento.getBoolean("activo") != true ||
                    rol == null
                ) {
                    finalizarSesion(
                        "Esta cuenta no tiene acceso autorizado."
                    )
                    return@addSnapshotListener
                }

                val clienteId = documento
                    .getLong("clienteId")
                    ?.takeIf { it in 1L..Int.MAX_VALUE.toLong() }
                    ?.toInt()

                _sesion.value = EstadoSesion.Autenticada(
                    SesionUsuario(
                        uid = uid,
                        correo = auth.currentUser?.email.orEmpty(),
                        rol = rol,
                        clienteId = clienteId
                    )
                )
            }
    }

    override suspend fun iniciarSesion(
        correo: String,
        clave: String
    ) {
        mensajeSalida = null

        auth.signInWithEmailAndPassword(
            correo.trim(),
            clave
        ).await()
    }

    override suspend fun recuperarContrasena(
        correo: String
    ) {
        try {
            auth.sendPasswordResetEmail(
                correo.trim()
            ).await()
        } catch (_: FirebaseAuthInvalidUserException) {
            // Evita revelar si una cuenta existe.
        }
    }

    override fun cerrarSesion() {
        finalizarSesion(null)
    }

    private fun finalizarSesion(mensaje: String?) {
        mensajeSalida = mensaje
        observadorPerfil?.remove()
        observadorPerfil = null

        _sesion.value = EstadoSesion.SinSesion(mensaje)
        auth.signOut()
    }
}
