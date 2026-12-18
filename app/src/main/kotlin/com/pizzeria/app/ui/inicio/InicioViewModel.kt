package com.pizzeria.app.ui.inicio

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.ResumenPizzeria
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** ViewModel de la pantalla principal del personal. */
class InicioViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    val resumen: StateFlow<ResumenPizzeria> =
        combine(repositorio.clientes, repositorio.pedidos, repositorio.repartidores) { clientes, pedidos, repartidores ->
            ResumenPizzeria.calcular(clientes, pedidos, repartidores)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ResumenPizzeria.calcular(repositorio.clientes.value, repositorio.pedidos.value, repositorio.repartidores.value)
        )

    /** Las 5 actividades más recientes del historial. */
    val actividadReciente: StateFlow<List<Actividad>> = repositorio.actividades
        .map { it.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repositorio.actividades.value.take(5))

    val promocionesActivas: StateFlow<Int> = repositorio.promociones
        .map { lista -> lista.count { it.activa } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val estadoRed: StateFlow<String> = repositorio.estadoRed
    val ultimaSincronizacion: StateFlow<String?> = repositorio.ultimaSincronizacion

    fun idUltimoPedido(): Long? = repositorio.pedidos.value.maxByOrNull { it.creadoEn }?.id
}
