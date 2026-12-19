package com.example.pizzeriaapp.model

object MotorAvisos {

    const val ANTICIPACION_MILLIS = 10 * 60 * 1000L

    fun generar(
        pedidos: List<PedidoPortal>,
        promociones: List<PromocionPortal>,
        estadosPrevios: Map<Int, String>,
        inicializado: Boolean,
        ahora: Long
    ): List<AvisoCliente> = buildList {

        for (pedido in pedidos) {
            val anterior = estadosPrevios[pedido.id]

            if (
                !pedido.archivado &&
                anterior != pedido.estado.name &&
                (inicializado || pedido.estaEnCurso())
            ) {
                val mensaje = when (pedido.estado) {
                    EstadoPedido.PENDIENTE ->
                        "Hemos recibido tu pedido."

                    EstadoPedido.EN_PREPARACION ->
                        "Tu pedido se esta preparando."

                    EstadoPedido.EN_CAMINO ->
                        "Tu pedido va en camino."

                    EstadoPedido.ENTREGADO ->
                        "Tu pedido ha sido entregado."

                    EstadoPedido.CANCELADO ->
                        "Tu pedido ha sido cancelado."
                }

                add(AvisoCliente(
                    clave = "pedido-${pedido.id}-${pedido.estado.name}",
                    tipo = TipoAviso.PEDIDO,
                    titulo = "Pedido #${pedido.id}",
                    mensaje = mensaje,
                    fechaHora = ahora
                ))
            }

            val entrega = pedido.entregaEstimadaMillis

            if (pedido.estaEnCurso() && entrega != null) {

                val restante = entrega - ahora

                if (restante in 1..ANTICIPACION_MILLIS) {
                    add(AvisoCliente(
                        clave = "proximo-${pedido.id}-$entrega",
                        tipo = TipoAviso.PROXIMIDAD,
                        titulo = "Entrega proxima - Pedido #${pedido.id}",
                        mensaje = "Se aproxima la hora estimada de entrega.",
                        fechaHora = ahora
                    ))
                }

                if (restante <= 0) {
                    add(AvisoCliente(
                        clave = "recordatorio-${pedido.id}-$entrega",
                        tipo = TipoAviso.RECORDATORIO,
                        titulo = "Recordatorio - Pedido #${pedido.id}",
                        mensaje = "Se alcanzo la hora estimada. Consulta el estado.",
                        fechaHora = ahora
                    ))
                }
            }
        }

        promociones.filter { it.vigente(ahora) }.forEach {
            add(AvisoCliente(
                clave = "promocion-${it.id}",
                tipo = TipoAviso.PROMOCION,
                titulo = it.titulo,
                mensaje = it.mensaje,
                fechaHora = ahora
            ))
        }
    }
}
