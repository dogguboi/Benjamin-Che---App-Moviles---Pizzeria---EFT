package com.pizzeria.app.ui.portal

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.Promocion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Datos que ve el cliente en su portal: solo los suyos. */
data class DatosPortal(
    val cliente: Cliente? = null,
    val enCurso: List<Pedido> = emptyList(),
    val historial: List<Pedido> = emptyList(),
    val entregados: Int = 0,
    val totalGastado: Int = 0
)

class PortalViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    private val clienteId = MutableStateFlow(0L)

    val datos: StateFlow<DatosPortal> =
        combine(clienteId, repositorio.clientes, repositorio.pedidos) { id, clientes, pedidos ->
            val propios = pedidos.filter { it.clienteId == id }
            val entregados = propios.filter { it.estado == EstadoPedido.ENTREGADO }
            DatosPortal(
                cliente = clientes.find { it.id == id },
                enCurso = propios.filter { it.estado.activo },
                historial = propios.filter { it.estado.finalizado },
                entregados = entregados.size,
                totalGastado = entregados.sumOf { it.total }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DatosPortal())

    val promociones: StateFlow<List<Promocion>> = repositorio.promociones
        .map { lista -> lista.filter { it.activa } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun iniciar(id: Long) {
        clienteId.value = id
    }

    /** El cliente puede actualizar su teléfono, dirección y preferencias de compra. */
    fun actualizarPerfil(cliente: Cliente) = conProgreso("Guardando tus datos...") {
        manejar(repositorio.guardarCliente(cliente)) { avisar("Tus datos fueron actualizados") }
    }
}
