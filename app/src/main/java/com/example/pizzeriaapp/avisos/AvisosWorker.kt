package com.example.pizzeriaapp.avisos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pizzeriaapp.PizzeriaApplication
import com.example.pizzeriaapp.model.EstadoSesion
import com.example.pizzeriaapp.model.RolUsuario
import com.example.pizzeriaapp.repository.EstadoPortal
import com.example.pizzeriaapp.repository.EstadoPromociones
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class AvisosWorker(
    contexto: Context,
    parametros: WorkerParameters
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PizzeriaApplication

        if (!app.habilitarAvisos) return Result.success()

        try {
            val sesion = withTimeoutOrNull(25000L) {
                app.autenticacion.sesion.first {
                    it != EstadoSesion.Verificando
                }
            } ?: return Result.retry()

            val usuario = (sesion as? EstadoSesion.Autenticada)?.usuario
                ?: return Result.success()

            if (
                usuario.rol != RolUsuario.CLIENTE ||
                usuario.uid != inputData.getString("uid") ||
                usuario.clienteId != inputData.getInt("clienteId", 0)
            ) {
                return Result.success()
            }

            return coroutineScope {
                val consultaPedidos = async {
                    withTimeoutOrNull(20000L) {
                        app.repositorio.observarPortal(usuario).first {
                            it != EstadoPortal.Cargando
                        }
                    }
                }

                val consultaPromociones = async {
                    withTimeoutOrNull(20000L) {
                        app.repositorio.observarPromociones(usuario).first {
                            it != EstadoPromociones.Cargando
                        }
                    }
                }

                val pedidos = consultaPedidos.await()
                val promociones = consultaPromociones.await()

                val datosPedidos =
                    (pedidos as? EstadoPortal.Disponible)?.pedidos

                val datosPromociones =
                    (promociones as? EstadoPromociones.Disponible)?.promociones

                app.gestorAvisos.procesar(
                    usuario,
                    datosPedidos,
                    datosPromociones
                )

                if (datosPedidos == null || datosPromociones == null)
                    Result.retry()
                else Result.success()
            }

        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return Result.retry()
        }
    }
}
