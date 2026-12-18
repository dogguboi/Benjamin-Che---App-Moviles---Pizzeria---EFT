package com.pizzeria.datos.logica

import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.CategoriaActividad
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import java.util.Calendar

/** Criterios de orden de la lista de pedidos. */
enum class OrdenPedidos(val etiqueta: String) {
    MAS_RECIENTES("Más recientes"),
    MAS_ANTIGUOS("Más antiguos"),
    MAYOR_TOTAL("Mayor total"),
    CLIENTE_AZ("Cliente (A-Z)");
}

/**
 * Filtro de pedidos: por estado (categoría), por tipo de entrega, por texto (cliente, código o pizza)
 * y con un orden. Un valor null significa "todos".
 */
data class FiltroPedidos(
    val estado: EstadoPedido? = null,
    val entrega: PreferenciaEntrega? = null,
    val texto: String = "",
    val orden: OrdenPedidos = OrdenPedidos.MAS_RECIENTES
) {
    fun aplicar(pedidos: List<Pedido>): List<Pedido> {
        val busqueda = texto.trim().lowercase()
        val filtrados = pedidos.filter { pedido ->
            (estado == null || pedido.estado == estado) &&
                (entrega == null || pedido.entrega == entrega) &&
                (busqueda.isEmpty() ||
                    pedido.nombreCliente.lowercase().contains(busqueda) ||
                    pedido.codigo.lowercase().contains(busqueda) ||
                    pedido.tipo.etiqueta.lowercase().contains(busqueda))
        }
        return when (orden) {
            OrdenPedidos.MAS_RECIENTES -> filtrados.sortedByDescending { it.creadoEn }
            OrdenPedidos.MAS_ANTIGUOS -> filtrados.sortedBy { it.creadoEn }
            OrdenPedidos.MAYOR_TOTAL -> filtrados.sortedByDescending { it.total }
            OrdenPedidos.CLIENTE_AZ -> filtrados.sortedBy { it.nombreCliente.lowercase() }
        }
    }

    /** Cantidad de pedidos por estado (para mostrar en las categorías). */
    fun conteoPorEstado(pedidos: List<Pedido>): Map<EstadoPedido, Int> =
        EstadoPedido.entries.associateWith { estado -> pedidos.count { it.estado == estado } }
}

enum class OrdenClientes(val etiqueta: String) {
    NOMBRE_AZ("Nombre (A-Z)"),
    MAS_PEDIDOS("Más pedidos"),
    MAS_RECIENTES("Registro más reciente");
}

data class FiltroClientes(
    val texto: String = "",
    val soloConPedidosActivos: Boolean = false,
    val orden: OrdenClientes = OrdenClientes.NOMBRE_AZ
) {
    fun aplicar(clientes: List<Cliente>, pedidos: List<Pedido>): List<Cliente> {
        val busqueda = texto.trim().lowercase()
        val pedidosPorCliente: Map<Long, List<Pedido>> = pedidos.groupBy { it.clienteId }
        val filtrados = clientes.filter { cliente ->
            val coincide = busqueda.isEmpty() ||
                cliente.nombre.lowercase().contains(busqueda) ||
                cliente.correo.lowercase().contains(busqueda) ||
                cliente.telefono.filter { it.isDigit() }.contains(busqueda.filter { it.isDigit() }.ifEmpty { "-" })
            val tieneActivos = pedidosPorCliente[cliente.id].orEmpty().any { it.estado.activo }
            coincide && (!soloConPedidosActivos || tieneActivos)
        }
        return when (orden) {
            OrdenClientes.NOMBRE_AZ -> filtrados.sortedBy { it.nombre.lowercase() }
            OrdenClientes.MAS_PEDIDOS -> filtrados.sortedByDescending { pedidosPorCliente[it.id].orEmpty().size }
            OrdenClientes.MAS_RECIENTES -> filtrados.sortedByDescending { it.registradoEn }
        }
    }
}

enum class PeriodoActividad(val etiqueta: String) {
    HOY("Hoy"),
    SEMANA("Últimos 7 días"),
    TODO("Todo");
}

/** Filtro avanzado del historial: categoría + período + texto, combinables. */
data class FiltroActividades(
    val categoria: CategoriaActividad? = null,
    val periodo: PeriodoActividad = PeriodoActividad.TODO,
    val texto: String = ""
) {
    fun aplicar(actividades: List<Actividad>, ahora: Long): List<Actividad> {
        val desde = when (periodo) {
            PeriodoActividad.HOY -> inicioDelDia(ahora)
            PeriodoActividad.SEMANA -> ahora - 7 * 24 * 60 * 60 * 1000L
            PeriodoActividad.TODO -> Long.MIN_VALUE
        }
        val busqueda = texto.trim().lowercase()
        return actividades
            .filter { it.fecha >= desde }
            .filter { categoria == null || it.tipo.categoria == categoria }
            .filter {
                busqueda.isEmpty() ||
                    it.descripcion.lowercase().contains(busqueda) ||
                    it.autor.lowercase().contains(busqueda) ||
                    it.tipo.etiqueta.lowercase().contains(busqueda)
            }
            .sortedByDescending { it.fecha }
    }

    private fun inicioDelDia(ahora: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ahora
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
