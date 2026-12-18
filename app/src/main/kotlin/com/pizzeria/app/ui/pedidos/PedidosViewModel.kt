package com.pizzeria.app.ui.pedidos

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.pizzeria.app.componentes.AvisosAutomaticos
import com.pizzeria.app.componentes.ExportadorPedidos
import com.pizzeria.app.componentes.Notificaciones
import com.pizzeria.app.componentes.SeguimientoPedidosService
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.logica.FiltroPedidos
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.repositorio.DatosPedido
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
import kotlinx.coroutines.withContext

/** ViewModel de pedidos: listado con filtros, formulario, detalle, cambios de estado y exportación. */
class PedidosViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    val clientes: StateFlow<List<Cliente>> = repositorio.clientes
    val todos: StateFlow<List<Pedido>> = repositorio.pedidos

    private val _filtro = MutableStateFlow(FiltroPedidos())
    val filtro: StateFlow<FiltroPedidos> = _filtro.asStateFlow()

    /** Lista filtrada y ordenada; se calcula fuera del hilo principal para mantener la UI fluida. */
    val pedidosFiltrados: StateFlow<List<Pedido>> = combine(repositorio.pedidos, _filtro) { pedidos, filtro ->
        filtro.aplicar(pedidos)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val conteoPorEstado: StateFlow<Map<EstadoPedido, Int>> = repositorio.pedidos
        .map { FiltroPedidos().conteoPorEstado(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Pedido recién guardado en el formulario (la pantalla navega y luego lo limpia). */
    var pedidoGuardado by mutableStateOf<Pedido?>(null)
        private set

    /** true cuando se elimina el pedido que se está viendo en el detalle. */
    var pedidoEliminado by mutableStateOf(false)
        private set

    fun cambiarFiltro(nuevo: FiltroPedidos) {
        _filtro.value = nuevo
    }

    fun pedido(id: Long): Flow<Pedido?> = repositorio.pedidos.map { lista -> lista.find { it.id == id } }

    fun historialDe(pedidoId: Long): Flow<List<Actividad>> =
        repositorio.actividades.map { lista -> lista.filter { it.pedidoId == pedidoId } }

    suspend fun cargarPedido(id: Long): Pedido? = repositorio.obtenerPedido(id)

    fun guardar(id: Long, datos: DatosPedido) = conProgreso(if (id == 0L) "Registrando pedido..." else "Guardando cambios...") {
        when (val resultado = repositorio.guardarPedido(id, datos)) {
            is Resultado.Exito -> pedidoGuardado = resultado.valor
            is Resultado.Error -> error = resultado.mensaje
        }
    }

    fun guardadoAtendido() {
        pedidoGuardado = null
    }

    /** Botón principal de cada pedido: avanza al siguiente estado según el tipo de entrega. */
    fun avanzar(pedido: Pedido) {
        val aplicacion = getApplication<Application>()
        when {
            pedido.estado == EstadoPedido.EN_PREPARACION -> conProgreso("Actualizando estado...") {
                manejar(repositorio.marcarListo(pedido.id)) { listo ->
                    // Condición predefinida: si se retira en el local, se avisa al cliente que ya puede ir.
                    if (listo.entrega == PreferenciaEntrega.RETIRO) Notificaciones.pedidoListoParaRetirar(aplicacion, listo)
                    avisar("${listo.codigo} está listo")
                }
            }
            pedido.estado == EstadoPedido.LISTO && pedido.entrega == PreferenciaEntrega.DOMICILIO ->
                conProgreso("Asignando repartidor...") {
                    manejar(repositorio.despacharPedido(pedido.id)) { enCamino ->
                        try {
                            SeguimientoPedidosService.iniciar(aplicacion, enCamino.id)
                            avisar("${enCamino.codigo} va en camino con ${enCamino.repartidor?.nombre ?: "un repartidor"}")
                        } catch (e: IllegalStateException) {
                            // Android no permite iniciar un servicio en primer plano si la app está en segundo plano.
                            avisar("No se pudo iniciar el seguimiento automático de ${enCamino.codigo}")
                        }
                    }
                }
            pedido.estado == EstadoPedido.LISTO -> conProgreso("Registrando entrega...") {
                manejar(repositorio.entregarEnLocal(pedido.id)) { entregado ->
                    AvisosAutomaticos.alEntregar(aplicacion, entregado)
                    avisar("${entregado.codigo} fue entregado en el local")
                }
            }
            else -> Unit
        }
    }

    fun cancelar(pedido: Pedido) = conProgreso("Cancelando pedido...") {
        manejar(repositorio.cancelarPedido(pedido.id)) { avisar("${it.codigo} fue cancelado") }
    }

    fun eliminar(pedido: Pedido) = conProgreso("Eliminando pedido...") {
        manejar(repositorio.eliminarPedido(pedido.id)) {
            pedidoEliminado = true
            avisar("${pedido.codigo} fue eliminado")
        }
    }

    /** Lee los pedidos a través del Content Provider y los entrega como CSV. */
    suspend fun exportar(): ExportadorPedidos.Exportacion = withContext(Dispatchers.IO) {
        ExportadorPedidos.exportarCsv(getApplication<Application>().contentResolver)
    }
}
