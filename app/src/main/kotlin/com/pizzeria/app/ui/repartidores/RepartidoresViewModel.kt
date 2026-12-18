package com.pizzeria.app.ui.repartidores

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.Repartidor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Repartidor junto al pedido que lleva en este momento (si tiene uno). */
data class RepartidorConPedido(val repartidor: Repartidor, val pedido: Pedido?)

/** ViewModel de repartidores: disponibilidad y seguimiento de lo que lleva cada uno. */
class RepartidoresViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    val repartidores: StateFlow<List<RepartidorConPedido>> =
        combine(repositorio.repartidores, repositorio.pedidos) { repartidores, pedidos ->
            // Un mapa por id evita recorrer toda la lista de pedidos por cada repartidor.
            val porId = pedidos.associateBy { it.id }
            repartidores
                .map { RepartidorConPedido(it, it.pedidoAsignadoId?.let(porId::get)) }
                .sortedWith(compareBy<RepartidorConPedido> { !it.repartidor.disponible }.thenBy { it.repartidor.distanciaKm })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
