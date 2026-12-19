package com.example.pizzeriaapp.repository

import com.example.pizzeriaapp.model.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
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
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import com.google.firebase.firestore.Source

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

    private val _archivados =
        MutableStateFlow<List<Pedido>>(emptyList())

    override val pedidosArchivados =
        _archivados.asStateFlow()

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
        _archivados.value = emptyList()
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
            val todos = documentos.map {
                MapeadorFirestore.pedido(it)
            }.sortedBy { it.id }

            _archivados.value = Collections.unmodifiableList(
                todos.filter { it.eliminado }
            )

            todos.filterNot { it.eliminado }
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
        fecha: LocalDate,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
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
                fecha = fecha,
                preferenciasEntrega = preferenciasEntrega?.trim()
                    ?.takeIf { it.isNotEmpty() },
                entregaEstimadaMillis = entregaEstimadaMillis
            ).registrarCreacion(actorActual())

            publicarPortal(transaccion, pedido)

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
                nuevoEstado, actorActual()
            )

            transaccion.update(
                referencia,
                mapOf(
                    "estado" to actualizado.estado.name,
                    "historial" to MapeadorFirestore.historial(actualizado)
                )
            )

            publicarPortal(transaccion, actualizado)

            actualizado

        }.await()
    }

    private suspend fun modificarCatalogo(
        coleccion: String,
        id: Int,
        datos: Map<String, Any?>
    ) {
        validarAcceso()
        require(id > 0) { "Identificador invalido." }

        db.runTransaction { transaccion ->
            val referencia = db.collection(coleccion)
                .document(id.toString())

            require(transaccion.get(referencia).exists()) {
                "El registro seleccionado no existe."
            }

            transaccion.set(referencia, datos)
            Unit
        }.await()
    }

    private suspend fun eliminarCatalogo(
        coleccion: String,
        id: Int
    ) {
        validarAcceso()
        require(id > 0) { "Identificador invalido." }

        db.runTransaction { transaccion ->
            val referencia = db.collection(coleccion)
                .document(id.toString())

            require(transaccion.get(referencia).exists()) {
                "El registro seleccionado no existe."
            }

            transaccion.delete(referencia)
            Unit
        }.await()
    }

    override suspend fun actualizarCliente(cliente: Cliente) {
        modificarCatalogo(
            "clientes", cliente.id,
            MapeadorFirestore.cliente(cliente)
        )
    }

    override suspend fun eliminarCliente(id: Int) {
        eliminarCatalogo("clientes", id)
    }

    override suspend fun actualizarProducto(producto: Producto) {
        modificarCatalogo(
            "productos", producto.id,
            MapeadorFirestore.producto(producto)
        )
    }

    override suspend fun eliminarProducto(id: Int) {
        eliminarCatalogo("productos", id)
    }

    override suspend fun actualizarRepartidor(repartidor: Repartidor) {
        require(repartidor.nombre.isNotBlank() &&
            repartidor.contacto.isNotBlank()) {
            "Completa los datos del repartidor."
        }

        modificarCatalogo(
            "repartidores", repartidor.posicion,
            MapeadorFirestore.repartidor(
                repartidor, repartidor.posicion
            )
        )
    }

    override suspend fun eliminarRepartidor(id: Int) {
        eliminarCatalogo("repartidores", id)
    }

    private fun actorActual(): String {
        validarAcceso()
        return requireNotNull(FirebaseAuth.getInstance().currentUser?.uid) {
            "No existe una sesion autenticada."
        }
    }

    private suspend fun modificarPedido(
        pedidoId: Int,
        operacion: (Transaction, Pedido, String) ->
            Pair<Pedido, Map<String, Any?>>
    ): Pedido {
        val actor = actorActual()

        return db.runTransaction { transaccion ->
            val referencia = db.collection("pedidos")
                .document(pedidoId.toString())

            val datos = transaccion.get(referencia).data
                ?: throw IllegalArgumentException("El pedido no existe.")

            val pedido = MapeadorFirestore.pedido(datos)

            val (actualizado, campos) =
                operacion(transaccion, pedido, actor)

            transaccion.update(
                referencia,
                campos + (
                    "historial" to MapeadorFirestore.historial(actualizado)
                )
            )

            publicarPortal(transaccion, actualizado)

            actualizado
        }.await()
    }

    override suspend fun editarPedido(
        pedidoId: Int,
        clienteId: Int,
        productoIds: List<Int>,
        notas: String?,
        preferenciasEntrega: String?,
        entregaEstimadaMillis: Long?
    ): Pedido = modificarPedido(pedidoId) { transaccion, pedido, actor ->

        val clienteDatos = transaccion.get(
            db.collection("clientes").document(clienteId.toString())
        ).data ?: throw IllegalArgumentException("El cliente no existe.")

        val cliente = MapeadorFirestore.cliente(clienteDatos)

        val productos = productoIds.distinct().associateWith { id ->
            val datos = transaccion.get(
                db.collection("productos").document(id.toString())
            ).data ?: throw IllegalArgumentException("El producto no existe.")

            MapeadorFirestore.producto(datos)
        }

        val actualizado = pedido.editar(
            cliente,
            productoIds.map { productos.getValue(it) },
            notas, preferenciasEntrega, entregaEstimadaMillis, actor
        )

        actualizado to mapOf(
            "clienteId" to cliente.id,
            "cliente" to MapeadorFirestore.cliente(cliente),
            "productos" to actualizado.productos.map {
                MapeadorFirestore.producto(it)
            },
            "notas" to actualizado.notas,
            "preferenciasEntrega" to actualizado.preferenciasEntrega,
            "entregaEstimadaMillis" to actualizado.entregaEstimadaMillis
        )
    }

    override suspend fun asignarRepartidor(
        pedidoId: Int,
        repartidorId: Int
    ): Pedido = modificarPedido(pedidoId) { transaccion, pedido, actor ->

        val datos = transaccion.get(
            db.collection("repartidores")
                .document(repartidorId.toString())
        ).data ?: throw IllegalArgumentException("El repartidor no existe.")

        val repartidor = MapeadorFirestore.repartidor(datos)
        val actualizado = pedido.asignarRepartidor(repartidor, actor)

        actualizado to mapOf(
            "repartidor" to MapeadorFirestore.repartidor(
                repartidor, repartidor.posicion
            )
        )
    }

    override suspend fun eliminarPedido(
        pedidoId: Int
    ): Pedido = modificarPedido(pedidoId) { _, pedido, actor ->
        pedido.eliminar(actor) to mapOf("eliminado" to true)
    }

    private fun publicarPortal(
        transaccion: Transaction,
        pedido: Pedido
    ) {
        val referencia = db.collection("pedidosPortal")
            .document(pedido.id.toString())

        transaccion.set(
            referencia,
            MapeadorPortal.documento(PedidoPortal.desde(pedido))
        )
    }

    private fun sesionClienteVigente(
        usuario: SesionUsuario
    ): Boolean {
        val actual = (
            autenticacion.sesion.value as? EstadoSesion.Autenticada
        )?.usuario

        return actual == usuario &&
            usuario.rol == RolUsuario.CLIENTE
    }

    override fun observarPortal(
        usuario: SesionUsuario
    ): Flow<EstadoPortal> = callbackFlow {

        if (!sesionClienteVigente(usuario)) {
            trySend(EstadoPortal.SinAcceso)
            close()
            return@callbackFlow
        }

        val clienteId = usuario.clienteId

        if (clienteId == null || clienteId <= 0) {
            trySend(EstadoPortal.SinVinculo)
            close()
            return@callbackFlow
        }

        trySend(EstadoPortal.Cargando)

        val observador = db.collection("pedidosPortal")
            .whereEqualTo("clienteId", clienteId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->

                if (!sesionClienteVigente(usuario)) {
                    trySend(EstadoPortal.SinAcceso)
                    close()
                    return@addSnapshotListener
                }

                if (error != null) {
                    trySend(EstadoPortal.Error(
                        "No fue posible consultar tus pedidos."
                    ))
                    close()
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
                    val pedidos = snapshot.documents.map {
                        MapeadorPortal.pedido(requireNotNull(it.data))
                    }.filter {
                        it.clienteId == clienteId
                    }.sortedByDescending {
                        it.id
                    }

                    trySend(
                        EstadoPortal.Disponible(
                            uid = usuario.uid,
                            clienteId = clienteId,
                            pedidos = Collections.unmodifiableList(pedidos)
                        )
                    )
                } catch (_: Exception) {
                    trySend(EstadoPortal.Error(
                        "No se pudieron interpretar los pedidos."
                    ))
                    close()
                }
            }

        awaitClose {
            observador.remove()
        }
    }

    override suspend fun sincronizarPortal(): Int {
        validarAcceso()

        val documentos = db.collection("pedidos")
            .get(Source.SERVER)
            .await()
            .documents

        var actualizados = 0

        for (documento in documentos) {
            validarAcceso()

            val modificado = db.runTransaction { transaccion ->

                val original = transaccion.get(documento.reference).data
                    ?: return@runTransaction false

                val pedido = MapeadorFirestore.pedido(original)
                val esperado = PedidoPortal.desde(pedido)

                val referencia = db.collection("pedidosPortal")
                    .document(pedido.id.toString())

                val existente = transaccion.get(referencia)

                val registrado = existente.data?.let {
                    runCatching {
                        MapeadorPortal.pedido(it)
                    }.getOrNull()
                }

                if (registrado == esperado) {
                    false
                } else {
                    publicarPortal(transaccion, pedido)
                    true
                }
            }.await()

            if (modificado) actualizados++
        }

        return actualizados
    }

    private fun sesionPromocionesVigente(
        usuario: SesionUsuario
    ): Boolean {
        val actual = (
            autenticacion.sesion.value as? EstadoSesion.Autenticada
        )?.usuario

        return actual == usuario &&
            (
                usuario.rol == RolUsuario.PERSONAL ||
                (
                    usuario.rol == RolUsuario.CLIENTE &&
                        (usuario.clienteId ?: 0) > 0
                )
            )
    }

    override fun observarPromociones(
        usuario: SesionUsuario
    ): Flow<EstadoPromociones> = callbackFlow {

        if (!sesionPromocionesVigente(usuario)) {
            trySend(EstadoPromociones.SinAcceso)
            close()
            return@callbackFlow
        }

        trySend(EstadoPromociones.Cargando)

        val coleccion = db.collection("promociones")

        val consulta =
            if (usuario.rol == RolUsuario.PERSONAL) coleccion
            else coleccion.whereEqualTo("activa", true)

        val observador = consulta.addSnapshotListener(
            MetadataChanges.INCLUDE
        ) { snapshot, error ->

            if (!sesionPromocionesVigente(usuario)) {
                trySend(EstadoPromociones.SinAcceso)
                close()
                return@addSnapshotListener
            }

            if (error != null) {
                trySend(EstadoPromociones.Error(
                    "No se pudieron consultar las promociones."
                ))
                close()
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
                val promociones = snapshot.documents.map {
                    MapeadorPromocion.promocion(
                        requireNotNull(it.data)
                    )
                }.sortedByDescending { it.inicioMillis }

                trySend(EstadoPromociones.Disponible(
                    usuario.uid,
                    Collections.unmodifiableList(promociones)
                ))
            } catch (_: Exception) {
                trySend(EstadoPromociones.Error(
                    "Los datos de promociones no son validos."
                ))
                close()
            }
        }

        awaitClose {
            observador.remove()
        }
    }

    override suspend fun publicarPromocion(
        titulo: String,
        mensaje: String,
        dias: Int
    ) {
        validarAcceso()

        val referencia = db.collection("promociones").document()

        val promocion = PromocionPortal.crear(
            referencia.id, titulo, mensaje, dias
        )

        referencia.set(
            MapeadorPromocion.documento(promocion)
        ).await()
    }

    override suspend fun desactivarPromocion(id: String) {
        validarAcceso()

        db.collection("promociones")
            .document(id)
            .update("activa", false)
            .await()
    }
}
