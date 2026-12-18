package com.pizzeria.app.componentes

import android.content.Context
import com.pizzeria.datos.logica.Tiempos
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.repositorio.RepositorioPizzeria

/** Reglas de las notificaciones que se disparan solas cuando se cumple una condición. */
object AvisosAutomaticos {

    /**
     * Al entregar un pedido: aviso de entrega y, si el cliente completa un múltiplo de
     * [Tiempos.ENTREGAS_PARA_BENEFICIO] entregas, aviso de beneficio por fidelidad.
     */
    suspend fun alEntregar(context: Context, pedido: Pedido) {
        Notificaciones.pedidoEntregado(context, pedido)
        val entregas = RepositorioPizzeria.obtener(context).contarEntregasDeCliente(pedido.clienteId)
        if (entregas > 0 && entregas % Tiempos.ENTREGAS_PARA_BENEFICIO == 0) {
            Notificaciones.beneficioFidelidad(context, pedido, entregas)
        }
    }
}
