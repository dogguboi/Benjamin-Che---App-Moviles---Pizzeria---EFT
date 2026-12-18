package com.pizzeria.app.componentes

import android.content.Context
import com.pizzeria.datos.logica.Tiempos
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * RECORDATORIOS AUTOMÁTICOS para el personal. Mientras la app está en ejecución, revisa los pedidos
 * cada [INTERVALO_MS] y avisa cuando se cumple una condición predefinida:
 *  - un pedido lleva más de 2 minutos en preparación;
 *  - un pedido a domicilio está listo hace más de 1 minuto y nadie lo ha despachado.
 * Cada aviso se envía una sola vez por pedido.
 */
object VigilantePedidos {

    private const val INTERVALO_MS = 15_000L

    private var trabajo: Job? = null
    private val avisosEnviados = mutableSetOf<String>()

    fun iniciar(context: Context, alcance: CoroutineScope) {
        if (trabajo?.isActive == true) return
        val aplicacion = context.applicationContext
        val repositorio = RepositorioPizzeria.obtener(aplicacion)
        trabajo = alcance.launch {
            repositorio.prepararDatosIniciales()
            while (isActive) {
                revisar(aplicacion, repositorio.pedidos.value, System.currentTimeMillis())
                delay(INTERVALO_MS)
            }
        }
    }

    private fun revisar(context: Context, pedidos: List<Pedido>, ahora: Long) {
        for (pedido in pedidos) {
            val atrasadoEnPreparacion = pedido.estado == EstadoPedido.EN_PREPARACION &&
                ahora - pedido.creadoEn > Tiempos.RECORDATORIO_PREPARACION_MS
            val listoSinDespachar = pedido.estado == EstadoPedido.LISTO &&
                pedido.entrega == PreferenciaEntrega.DOMICILIO &&
                ahora - pedido.actualizadoEn > Tiempos.RECORDATORIO_LISTO_MS

            if (atrasadoEnPreparacion && avisosEnviados.add("preparacion-${pedido.id}")) {
                Notificaciones.recordatorio(context, pedido, "Lleva más de 2 minutos en preparación.")
            }
            if (listoSinDespachar && avisosEnviados.add("listo-${pedido.id}")) {
                Notificaciones.recordatorio(context, pedido, "Está listo y aún no sale a reparto. Asigna un repartidor.")
            }
        }
    }
}
