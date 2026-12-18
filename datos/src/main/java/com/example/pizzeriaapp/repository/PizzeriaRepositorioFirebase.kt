package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Transaction
import java.time.LocalDate
import java.util.Collections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class PizzeriaRepositorioFirebase(
    private val autenticacion: AutenticacionRepositorio,
    private val db: FirebaseFirestore =
        ConexionFirestore.instancia
) : PizzeriaRepositorio {

    private val alcance = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    private val observadores =
        mutableListOf<ListenerRegistration>()

    private val coleccionesCargadas =
        mutableSetOf<String>()

    private var generacion = 0

    private val _estadoDatos =
        MutableStateFlow(EstadoDatos.SIN_ACCESO)

    override val estadoDatos =
        _estadoDatos.asStateFlow()

    private val _clientes =
        MutableStateFlow<List<Cliente>>(emptyList())

    override val clientesRegistrados =
        _clientes.asStateFlow()

    private val _productos =
        MutableStateFlow<List<Producto>>(emptyList())

    override val productosRegistrados =
        _productos.asStateFlow()

    private val _pedidos =
        MutableStateFlow<List<Pedido>>(emptyList())

    override val pedidosRegistrados =
        _pedidos.asStateFlow()

    private val _repartidores =
        MutableStateFlow<List<Repartidor>>(emptyList())

    override val repartidoresRegistrados =
        _repartidores.asStateFlow()

    private val _resumen = MutableStateFlow(
        ResumenPizzeria(0, 0, null)
    )

    override val resumen =
        _resumen.asStateFlow()

    init {
        alcance.launch {
            autenticacion.sesion.collect { sesion ->
                limpiar()

                if (
                    sesion is EstadoSesion.Autenticada &&
                    sesion.usuario.rol == RolUsuario.PERSONAL
                ) {
                    iniciarObservacion()
                }
            }
        }
    }

    private fun validarAcceso() {
        check(esPersonal()) {
            "No existe una sesion de personal autorizada."
        }
    }

    private fun esPersonal(): Boolean {
        val sesion = autenticacion.sesion.value

        return sesion is EstadoSesion.Autenticada &&
            sesion.usuario.rol == RolUsuario.PERSONAL
    }

    private fun limpiar(
        estado: EstadoDatos = EstadoDatos.SIN_ACCESO
    ) {
        generacion++

        observadores.forEach { it.remove() }
        observadores.clear()
        coleccionesCargadas.clear()

        _clientes.value = emptyList()
        _productos.value = emptyList()
        _pedidos.value = emptyList()
        _repartidores.value = emptyList()

        actualizarResumen()
        _estadoDatos.value = estado
    }

    private fun iniciarObservacion() {
        _estadoDatos.value = EstadoDatos.CARGANDO

        val actual = generacion

        observar(
            "clientes",
            _clientes,
            actual
        ) { documentos ->
            documentos.map {
                MapeadorFirestore.cliente(it)
            }.sortedBy { it.id }
        }

        observar(
            "productos",
            _productos,
            actual
        ) { documentos ->
            documentos.map {
                MapeadorFirestore.producto(it)
            }.sortedBy { it.id }
        }

        observar(
            "pedidos",
            _pedidos,
            actual
        ) { documentos ->
            documentos.map {
                MapeadorFirestore.pedido(it)
            }.sortedBy { it.id }
        }

        observar(
            "repartidores",
            _repartidores,
            actual
        ) { documentos ->
            documentos.map {
                MapeadorFirestore.repartidor(it)
            }.sortedBy { it.posicion }
        }
    }

    private fun <T> observar(
        coleccion: String,
        destino: MutableStateFlow<List<T>>,
        version: Int,
        convertir: (List<Map<String, Any?>>) -> List<T>
    ) {
        val observador = db.collection(coleccion)
            .addSnapshotListener(
                MetadataChanges.INCLUDE
            ) { snapshot, error ->

                if (version != generacion || !esPersonal()) {
                    return@addSnapshotListener
                }

                if (error != null) {
                    limpiar(EstadoDatos.ERROR)
                    return@addSnapshotListener
                }

                if (
                    snapshot == null ||
                    snapshot.metadata.isFromCache ||
                    snapshot.metadata.hasPendingWrites()
                ) {
                    return@addSnapshotListener
                }

                try {
                    val documentos = snapshot.documents.map {
                        requireNotNull(it.data)
                    }

                    destino.value =
                        Collections.unmodifiableList(
                            convertir(documentos).toList()
                        )

                    coleccionesCargadas.add(coleccion)

                    actualizarResumen()

                    if (coleccionesCargadas.size == 4) {
                        _estadoDatos.value =
                            EstadoDatos.DISPONIBLE
                    }

                } catch (_: Exception) {
                    limpiar(EstadoDatos.ERROR)
                }
            }

        observadores.add(observador)
    }

    private fun actualizarResumen() {
        _resumen.value = ResumenPizzeria(
            totalClientes = _clientes.value.size,
            totalPedidos = _pedidos.value.size,
            ultimoCliente =
                _clientes.value.lastOrNull()?.nombre
        )
    }

    private suspend fun <T> crear(
        coleccion: String,
        construir: (Transaction, Int) ->
            Pair<T, Map<String, Any?>>
    ): T {
        validarAcceso()

        return db.runTransaction { transaccion ->

            val contador = db.collection("contadores")
                .document(coleccion)

            val ultimo = transaccion.get(contador)
                .getLong("ultimoId") ?: 0L

            check(ultimo in 0L until Int.MAX_VALUE.toLong()) {
                "No es posible asignar otro identificador."
            }

            val id = (ultimo + 1).toInt()

            val referencia = db.collection(coleccion)
                .document(id.toString())

            check(!transaccion.get(referencia).exists()) {
                "El identificador ya existe."
            }

            val (resultado, documento) =
                construir(transaccion, id)

            transaccion.set(
                contador,
                mapOf("ultimoId" to id)
            )

            transaccion.set(
                referencia,
                documento
            )

            resultado

        }.await()
    }

    override suspend fun registrarCliente(
        cliente: Cliente
    ) {
        crear("clientes") { _, id ->
            Unit to MapeadorFirestore.cliente(cliente, id)
        }
    }

    override suspend fun registrarProducto(
        producto: Producto
    ) {
        crear("productos") { _, id ->
            Unit to MapeadorFirestore.producto(producto, id)
        }
    }

    override suspend fun registrarRepartidor(
        repartidor: Repartidor
    ) {
        require(
            repartidor.nombre.isNotBlank() &&
            repartidor.contacto.isNotBlank()
        ) {
            "Completa los datos del repartidor."
        }

        crear("repartidores") { _, id ->
            Unit to MapeadorFirestore.repartidor(
                repartidor, id
            )
        }
    }

    override suspend fun registrarPedido(
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        fecha: LocalDate
    ): Pedido {
        require(productoIds.isNotEmpty()) {
            "Selecciona al menos un producto."
        }

        return crear("pedidos") { transaccion, id ->

            val datosCliente = transaccion.get(
                db.collection("clientes")
                    .document(clienteId.toString())
            ).data ?: throw IllegalArgumentException(
                "El cliente seleccionado no existe."
            )

            val cliente = MapeadorFirestore.cliente(
                datosCliente
            )

            val catalogo = productoIds.distinct()
                .associateWith { productoId ->

                    val datos = transaccion.get(
                        db.collection("productos")
                            .document(productoId.toString())
                    ).data ?: throw IllegalArgumentException(
                        "El producto seleccionado no existe: $productoId."
                    )

                    MapeadorFirestore.producto(datos)
                }

            val pedido = Pedido(
                id = id,
                cliente = cliente,
                productos = productoIds.map {
                    catalogo.getValue(it)
                },
                notas = notas?.trim()
                    ?.takeIf { it.isNotEmpty() },
                fecha = fecha
            )

            pedido to MapeadorFirestore.pedido(pedido)
        }
    }

    override suspend fun actualizarEstadoPedido(
        pedidoId: Int,
        nuevoEstado: EstadoPedido
    ): Pedido {

        validarAcceso()

        return db.runTransaction { transaccion ->

            val referencia = db.collection("pedidos")
                .document(pedidoId.toString())

            val documento = transaccion.get(
                referencia
            ).data ?: throw IllegalArgumentException(
                "El pedido seleccionado no existe: $pedidoId."
            )

            val pedido = MapeadorFirestore.pedido(
                documento
            )

            val actualizado = pedido.cambiarEstado(
                nuevoEstado
            )

            transaccion.update(
                referencia,
                "estado",
                actualizado.estado.name
            )

            actualizado

        }.await()
    }
}
