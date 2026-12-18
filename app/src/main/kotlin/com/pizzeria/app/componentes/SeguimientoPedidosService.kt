package com.pizzeria.app.componentes

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.pizzeria.datos.logica.Despacho
import com.pizzeria.datos.logica.Tiempos
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import com.pizzeria.datos.repositorio.Resultado
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano que sigue cada pedido despachado y avisa al cliente automáticamente:
 *  1. Al salir:              "Tu pedido va en camino".
 *  2. Cuando falta poco:     "¡Tu pedido está por llegar!" (quedan [Tiempos.AVISO_POR_LLEGAR_MS] o menos).
 *  3. Al completar el viaje: marca el pedido como entregado y avisa (más el beneficio de fidelidad si corresponde).
 *
 * Al ser un servicio en primer plano, sigue funcionando con la app en segundo plano.
 */
class SeguimientoPedidosService : Service() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val pedidosEnSeguimiento = mutableSetOf<Long>()
    private val repositorio by lazy { RepositorioPizzeria.obtener(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val idPedido = intent?.getLongExtra(EXTRA_ID_PEDIDO, 0L) ?: 0L
        val esNuevo = idPedido > 0 && pedidosEnSeguimiento.add(idPedido)

        // Android exige llamar a startForeground poco después de startForegroundService.
        pasarAPrimerPlano()

        if (esNuevo) {
            alcance.launch { seguirPedido(idPedido) }
        } else if (pedidosEnSeguimiento.isEmpty()) {
            detener()
        }
        return START_NOT_STICKY
    }

    private suspend fun seguirPedido(idPedido: Long) {
        try {
            val pedido = repositorio.obtenerPedido(idPedido)
            if (pedido == null || pedido.estado != EstadoPedido.EN_CAMINO) return
            Notificaciones.pedidoEnCamino(this, pedido)

            val salida = pedido.salidaEn ?: System.currentTimeMillis()
            val llegada = salida + Tiempos.ENTREGA_MS

            // Condición 1: cuando falta poco para la llegada.
            delay((llegada - Tiempos.AVISO_POR_LLEGAR_MS - System.currentTimeMillis()).coerceAtLeast(0))
            val enRuta = repositorio.obtenerPedido(idPedido)
            if (enRuta == null || enRuta.estado != EstadoPedido.EN_CAMINO) return
            Notificaciones.pedidoPorLlegar(this, enRuta, Despacho.segundosParaLlegar(salida, System.currentTimeMillis()))

            // Condición 2: se cumplió el tiempo del viaje.
            delay((llegada - System.currentTimeMillis()).coerceAtLeast(0))
            when (val resultado = repositorio.completarEntrega(idPedido)) {
                is Resultado.Exito -> AvisosAutomaticos.alEntregar(this, resultado.valor)
                is Resultado.Error -> Unit // El pedido cambió mientras viajaba; no hay nada que avisar.
            }
        } finally {
            pedidosEnSeguimiento.remove(idPedido)
            if (pedidosEnSeguimiento.isEmpty()) detener() else pasarAPrimerPlano()
        }
    }

    private fun pasarAPrimerPlano() {
        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(
            this,
            Notificaciones.ID_SEGUIMIENTO,
            Notificaciones.seguimientoActivo(this, pedidosEnSeguimiento.size),
            tipo
        )
    }

    private fun detener() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        alcance.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID_PEDIDO = "com.pizzeria.app.extra.SEGUIMIENTO_PEDIDO"

        /** Inicia el seguimiento de un pedido (intent explícito hacia el Service). */
        fun iniciar(context: Context, idPedido: Long) {
            val intent = Intent(context, SeguimientoPedidosService::class.java).putExtra(EXTRA_ID_PEDIDO, idPedido)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
