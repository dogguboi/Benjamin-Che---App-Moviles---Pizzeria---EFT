package com.pizzeria.app.ui.clientes

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.logica.FiltroClientes
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.repositorio.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** ViewModel de clientes: listado con filtros, formulario, ficha y eliminación. */
class ClientesViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    val pedidos: StateFlow<List<Pedido>> = repositorio.pedidos

    private val _filtro = MutableStateFlow(FiltroClientes())
    val filtro: StateFlow<FiltroClientes> = _filtro.asStateFlow()

    val clientesFiltrados: StateFlow<List<Cliente>> =
        combine(repositorio.clientes, repositorio.pedidos, _filtro) { clientes, pedidos, filtro ->
            filtro.aplicar(clientes, pedidos)
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var clienteGuardado by mutableStateOf<Cliente?>(null)
        private set

    var clienteEliminado by mutableStateOf(false)
        private set

    fun cambiarFiltro(nuevo: FiltroClientes) {
        _filtro.value = nuevo
    }

    fun cliente(id: Long): Flow<Cliente?> = repositorio.clientes.map { lista -> lista.find { it.id == id } }

    fun pedidosDe(id: Long): Flow<List<Pedido>> =
        repositorio.pedidos.map { lista -> lista.filter { it.clienteId == id }.sortedByDescending { it.creadoEn } }

    fun actividadDe(id: Long): Flow<List<Actividad>> =
        repositorio.actividades.map { lista -> lista.filter { it.clienteId == id } }

    fun guardar(cliente: Cliente) = conProgreso(if (cliente.id == 0L) "Registrando cliente..." else "Guardando cambios...") {
        when (val resultado = repositorio.guardarCliente(cliente)) {
            is Resultado.Exito -> clienteGuardado = resultado.valor
            is Resultado.Error -> error = resultado.mensaje
        }
    }

    fun guardadoAtendido() {
        clienteGuardado = null
    }

    fun eliminar(cliente: Cliente) = conProgreso("Eliminando cliente...") {
        manejar(repositorio.eliminarCliente(cliente.id)) {
            clienteEliminado = true
            avisar("${cliente.nombre} fue eliminado")
        }
    }
}
