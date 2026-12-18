package com.pizzeria.app.ui.historial

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.logica.FiltroActividades
import com.pizzeria.datos.modelo.Actividad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** Historial de actividades con filtros por categoría, período y texto. */
class HistorialViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    private val _filtro = MutableStateFlow(FiltroActividades())
    val filtro: StateFlow<FiltroActividades> = _filtro.asStateFlow()

    val actividades: StateFlow<List<Actividad>> = combine(repositorio.actividades, _filtro) { lista, filtro ->
        filtro.aplicar(lista, System.currentTimeMillis())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cambiarFiltro(nuevo: FiltroActividades) {
        _filtro.value = nuevo
    }
}
