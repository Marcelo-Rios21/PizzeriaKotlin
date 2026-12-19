package com.example.pizzeriaapp.avisos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.pizzeriaapp.MainActivity
import com.example.pizzeriaapp.model.*
import com.example.pizzeriaapp.repository.AutenticacionRepositorio
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class BandejaAvisos(
    val cuenta: String? = null,
    val avisos: List<AvisoCliente> = emptyList()
)

fun claveCuenta(usuario: SesionUsuario): String =
    MessageDigest.getInstance("SHA-256")
        .digest("${usuario.uid}:${usuario.clienteId}".toByteArray())
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }

class GestorAvisos(
    private val contexto: Context,
    private val autenticacion: AutenticacionRepositorio
) {
    private val bloqueo = Any()

    private val alcance = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    private val _bandeja = MutableStateFlow(BandejaAvisos())
    val bandeja = _bandeja.asStateFlow()

    private val programados = mutableSetOf<String>()

    private val preferenciasGenerales =
        contexto.getSharedPreferences(
            "configuracion_avisos", Context.MODE_PRIVATE
        )

    private fun preferencias(cuenta: String): SharedPreferences =
        contexto.getSharedPreferences(
            "avisos_$cuenta", Context.MODE_PRIVATE
        )

    private fun cuentaCliente(
        sesion: EstadoSesion
    ): SesionUsuario? {
        val usuario = (sesion as? EstadoSesion.Autenticada)?.usuario

        return usuario?.takeIf {
            it.rol == RolUsuario.CLIENTE &&
                (it.clienteId ?: 0) > 0
        }
    }

    private fun vigente(usuario: SesionUsuario): Boolean =
        cuentaCliente(autenticacion.sesion.value) == usuario

    fun iniciar() {
        crearCanales()

        alcance.launch {
            autenticacion.sesion.collect { sesion ->

                if (sesion == EstadoSesion.Verificando) {
                    _bandeja.value = BandejaAvisos()
                    return@collect
                }

                val usuario = cuentaCliente(sesion)
                val cuenta = usuario?.let { claveCuenta(it) }

                val anterior = preferenciasGenerales.getString(
                    "cuenta", null
                )

                if (cuenta != anterior) {
                    anterior?.let {
                        WorkManager.getInstance(contexto)
                            .cancelAllWorkByTag("avisos-$it")
                    }

                    NotificationManagerCompat.from(contexto)
                        .cancelAll()

                    synchronized(bloqueo) {
                        programados.clear()
                    }

                    preferenciasGenerales.edit()
                        .putString("cuenta", cuenta)
                        .apply()

                    _bandeja.value = BandejaAvisos()
                }

                if (usuario != null && cuenta != null) {
                    _bandeja.value = BandejaAvisos(
                        cuenta,
                        leerAvisos(preferencias(cuenta))
                    )

                    planificarRevision(usuario)
                } else {
                    _bandeja.value = BandejaAvisos()
                }
            }
        }
    }

    fun marcarSolicitudInicial(): Boolean {
        if (preferenciasGenerales.getBoolean(
            "permisoSolicitado", false
        )) {
            return false
        }

        preferenciasGenerales.edit()
            .putBoolean("permisoSolicitado", true)
            .apply()

        return true
    }

    private fun leerAvisos(
        preferencias: SharedPreferences
    ): List<AvisoCliente> = runCatching {
        val arreglo = JSONArray(
            preferencias.getString("bandeja", "[]") ?: "[]"
        )

        (0 until arreglo.length()).map { indice ->
            val objeto = arreglo.getJSONObject(indice)

            AvisoCliente(
                clave = objeto.getString("clave"),
                tipo = TipoAviso.valueOf(objeto.getString("tipo")),
                titulo = objeto.getString("titulo"),
                mensaje = objeto.getString("mensaje"),
                fechaHora = objeto.getLong("fechaHora")
            )
        }
    }.getOrDefault(emptyList())

    private fun leerEstados(
        preferencias: SharedPreferences
    ): Map<Int, String> = runCatching {
        val objeto = JSONObject(
            preferencias.getString("estados", "{}") ?: "{}"
        )

        objeto.keys().asSequence().mapNotNull {
            val id = it.toIntOrNull() ?: return@mapNotNull null
            id to objeto.getString(it)
        }.toMap()
    }.getOrDefault(emptyMap())

    suspend fun procesar(
        usuario: SesionUsuario,
        pedidos: List<PedidoPortal>?,
        promociones: List<PromocionPortal>?,
        ahora: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {

        synchronized(bloqueo) {
            if (!vigente(usuario)) return@synchronized

            val cuenta = claveCuenta(usuario)
            val prefs = preferencias(cuenta)

            val anteriores = leerEstados(prefs)
            val inicializado = prefs.getBoolean("inicializado", false)

            val recibidos = prefs.getStringSet(
                "recibidos", emptySet()
            ).orEmpty().toMutableSet()

            val nuevos = MotorAvisos.generar(
                pedidos.orEmpty(),
                promociones.orEmpty(),
                anteriores,
                inicializado,
                ahora
            ).distinctBy { it.clave }.filter {
                it.clave !in recibidos
            }

            val bandejaActualizada = (
                nuevos.asReversed() + leerAvisos(prefs)
            ).take(100)

            nuevos.forEach { recibidos.add(it.clave) }

            val estados = pedidos?.associate {
                it.id to it.estado.name
            } ?: anteriores

            if (
                nuevos.isNotEmpty() ||
                estados != anteriores ||
                (!inicializado && pedidos != null)
            ) {
                val jsonBandeja = JSONArray()

                bandejaActualizada.forEach {
                    jsonBandeja.put(
                        JSONObject()
                            .put("clave", it.clave)
                            .put("tipo", it.tipo.name)
                            .put("titulo", it.titulo)
                            .put("mensaje", it.mensaje)
                            .put("fechaHora", it.fechaHora)
                    )
                }

                val jsonEstados = JSONObject()

                estados.forEach { (id, estado) ->
                    jsonEstados.put(id.toString(), estado)
                }

                prefs.edit()
                    .putString("bandeja", jsonBandeja.toString())
                    .putStringSet("recibidos", recibidos.toSet())
                    .putString("estados", jsonEstados.toString())
                    .putBoolean(
                        "inicializado",
                        inicializado || pedidos != null
                    )
                    .commit()
            }

            if (vigente(usuario)) {
                _bandeja.value = BandejaAvisos(
                    cuenta, bandejaActualizada
                )

                nuevos.forEach {
                    if (vigente(usuario) && permitido(contexto)) {
                        publicar(it, cuenta)
                    }
                }

                pedidos?.let {
                    planificarEntregas(usuario, it, ahora)
                }
            }
        }
    }

    private fun datosTrabajo(usuario: SesionUsuario): Data =
        workDataOf(
            "uid" to usuario.uid,
            "clienteId" to (usuario.clienteId ?: 0)
        )

    private fun restricciones(): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

    private fun planificarRevision(usuario: SesionUsuario) {
        val cuenta = claveCuenta(usuario)

        val trabajo = PeriodicWorkRequestBuilder<AvisosWorker>(
            15, TimeUnit.MINUTES
        )
            .setConstraints(restricciones())
            .setInputData(datosTrabajo(usuario))
            .addTag("avisos-$cuenta")
            .build()

        WorkManager.getInstance(contexto)
            .enqueueUniquePeriodicWork(
                "revision-$cuenta",
                ExistingPeriodicWorkPolicy.KEEP,
                trabajo
            )
    }

    private fun planificarEntregas(
        usuario: SesionUsuario,
        pedidos: List<PedidoPortal>,
        ahora: Long
    ) {
        val cuenta = claveCuenta(usuario)

        for (pedido in pedidos.filter { it.estaEnCurso() }) {
            val entrega = pedido.entregaEstimadaMillis ?: continue

            for (momento in listOf(
                entrega - MotorAvisos.ANTICIPACION_MILLIS,
                entrega
            )) {
                if (momento <= ahora) continue

                val nombre = "entrega-$cuenta-${pedido.id}-$momento"

                if (!programados.add(nombre)) continue

                val trabajo = OneTimeWorkRequestBuilder<AvisosWorker>()
                    .setInitialDelay(
                        momento - ahora, TimeUnit.MILLISECONDS
                    )
                    .setConstraints(restricciones())
                    .setInputData(datosTrabajo(usuario))
                    .addTag("avisos-$cuenta")
                    .build()

                WorkManager.getInstance(contexto)
                    .enqueueUniqueWork(
                        nombre,
                        ExistingWorkPolicy.KEEP,
                        trabajo
                    )
            }
        }
    }

    private fun crearCanales() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val gestor = contexto.getSystemService(
                NotificationManager::class.java
            )

            gestor.createNotificationChannel(
                NotificationChannel(
                    "pedidos",
                    "Pedidos y entregas",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )

            gestor.createNotificationChannel(
                NotificationChannel(
                    "promociones",
                    "Promociones",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    private fun publicar(aviso: AvisoCliente, cuenta: String) {
        val canal =
            if (aviso.tipo == TipoAviso.PROMOCION)
                "promociones" else "pedidos"

        val intent = Intent(
            contexto, MainActivity::class.java
        ).addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )

        val pendiente = PendingIntent.getActivity(
            contexto,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(
            contexto, canal
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.mensaje)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(aviso.mensaje)
            )
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(pendiente)
            .setAutoCancel(true)
            .build()

        try {
            if (permitido(contexto)) {
                NotificationManagerCompat.from(contexto)
                    .notify("$cuenta-${aviso.clave}", 0, notificacion)
            }
        } catch (_: SecurityException) {
            // El permiso puede haber sido revocado.
        }
    }

    companion object {
        fun permitido(contexto: Context): Boolean =
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    contexto, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) && NotificationManagerCompat.from(contexto)
                .areNotificationsEnabled()
    }
}
