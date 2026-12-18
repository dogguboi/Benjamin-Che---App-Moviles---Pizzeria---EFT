package com.pizzeria.datos.modelo

import com.pizzeria.datos.logica.Precios
import com.pizzeria.utilidades.Formato
import java.util.Locale

/** Rol del usuario que inicia sesión. */
enum class Rol(val etiqueta: String) {
    PERSONAL("Personal autorizado"),
    CLIENTE("Cliente");
}

/** Usuario que inició sesión (sin datos sensibles: nunca contiene la contraseña ni su hash). */
data class Usuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val clienteId: Long?
)

data class Cliente(
    val id: Long = 0,
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val preferencias: String = "",
    val registradoEn: Long = 0
)

data class Repartidor(
    val id: Long,
    val nombre: String,
    val telefono: String,
    val vehiculo: String,
    val distanciaKm: Double,
    val pedidoAsignadoId: Long? = null,
    val entregasHoy: Int = 0
) {
    val disponible: Boolean get() = pedidoAsignadoId == null
}

/** "P-007" a partir del id numérico. */
fun codigoPedido(id: Long): String = "P-%03d".format(Locale.ROOT, id)

/** "P-007" o "7" -> 7. Devuelve null si el texto no es un código válido. */
fun idDesdeCodigo(codigo: String): Long? =
    codigo.trim().uppercase(Locale.ROOT).removePrefix("P-").toLongOrNull()?.takeIf { it > 0 }

/** Pedido con todo su detalle: tipo de pizza, tamaño, ingredientes y preferencias de entrega. */
data class Pedido(
    val id: Long,
    val clienteId: Long,
    val cliente: Cliente?,
    val tipo: TipoPizza,
    val tamano: Tamano,
    val extras: List<String>,
    val cantidad: Int,
    val entrega: PreferenciaEntrega,
    val direccion: String,
    val notas: String?,
    val estado: EstadoPedido,
    val repartidor: Repartidor?,
    val creadoEn: Long,
    val actualizadoEn: Long,
    val salidaEn: Long?
) {
    val codigo: String get() = codigoPedido(id)
    val nombreCliente: String get() = cliente?.nombre ?: "Cliente eliminado"

    val precioUnitario: Int get() = Precios.precioUnitario(tipo, tamano, extras.size)
    val subtotal: Int get() = Precios.subtotal(tipo, tamano, extras.size, cantidad)
    val descuento: Int get() = Precios.descuento(tipo, tamano, extras.size, cantidad)
    val costoEntrega: Int get() = entrega.costo
    val total: Int get() = Precios.total(tipo, tamano, extras.size, cantidad, entrega)

    /** "2 x Pepperoni Familiar + Champiñones, Tocino" */
    fun descripcion(): String {
        val base = "$cantidad x ${tipo.etiqueta} ${tamano.etiqueta}"
        return if (extras.isEmpty()) base else "$base + ${extras.joinToString()}"
    }

    /** Ingredientes completos: los de la receta y los agregados. */
    fun ingredientes(): List<String> = tipo.ingredientes + extras.map { it.lowercase() }

    fun descripcionEstado(): String = when (estado) {
        EstadoPedido.EN_PREPARACION -> "Estamos preparando el pedido"
        EstadoPedido.LISTO ->
            if (entrega == PreferenciaEntrega.RETIRO) "Listo para retirar en el local" else "Listo, esperando repartidor"
        EstadoPedido.EN_CAMINO -> "En camino con ${repartidor?.nombre ?: "un repartidor"}"
        EstadoPedido.ENTREGADO -> "Entregado"
        EstadoPedido.CANCELADO -> "Pedido cancelado"
    }

    fun textoParaCompartir(): String = buildString {
        appendLine("Pedido $codigo - ${estado.etiqueta}")
        appendLine("Cliente: $nombreCliente")
        appendLine("Pizza: ${descripcion()}")
        appendLine("Entrega: ${entrega.etiqueta}${if (entrega == PreferenciaEntrega.DOMICILIO) " ($direccion)" else ""}")
        if (descuento > 0) appendLine("Descuento: -${Formato.clp(descuento)}")
        appendLine("Total: ${Formato.clp(total)}")
        notas?.let { appendLine("Notas: $it") }
    }.trimEnd()
}

/** Categorías para agrupar y filtrar el historial de actividades. */
enum class CategoriaActividad(val etiqueta: String) {
    PEDIDOS("Pedidos"),
    ENTREGAS("Entregas"),
    CLIENTES("Clientes"),
    SESIONES("Sesiones"),
    PROMOCIONES("Promociones");
}

enum class TipoActividad(val etiqueta: String, val categoria: CategoriaActividad) {
    PEDIDO_CREADO("Pedido creado", CategoriaActividad.PEDIDOS),
    PEDIDO_EDITADO("Pedido editado", CategoriaActividad.PEDIDOS),
    PEDIDO_ESTADO("Cambio de estado", CategoriaActividad.PEDIDOS),
    PEDIDO_CANCELADO("Pedido cancelado", CategoriaActividad.PEDIDOS),
    PEDIDO_ELIMINADO("Pedido eliminado", CategoriaActividad.PEDIDOS),
    ENTREGA_INICIADA("Salida a reparto", CategoriaActividad.ENTREGAS),
    ENTREGA_COMPLETADA("Entrega completada", CategoriaActividad.ENTREGAS),
    CLIENTE_CREADO("Cliente registrado", CategoriaActividad.CLIENTES),
    CLIENTE_EDITADO("Cliente actualizado", CategoriaActividad.CLIENTES),
    CLIENTE_ELIMINADO("Cliente eliminado", CategoriaActividad.CLIENTES),
    SESION_INICIADA("Inicio de sesión", CategoriaActividad.SESIONES),
    SESION_FALLIDA("Intento fallido", CategoriaActividad.SESIONES),
    CONTRASENA_RECUPERACION("Código de recuperación", CategoriaActividad.SESIONES),
    CONTRASENA_RESTABLECIDA("Contraseña restablecida", CategoriaActividad.SESIONES),
    PROMOCION_CREADA("Promoción creada", CategoriaActividad.PROMOCIONES),
    PROMOCION_ACTUALIZADA("Promoción actualizada", CategoriaActividad.PROMOCIONES),
    PROMOCION_ELIMINADA("Promoción eliminada", CategoriaActividad.PROMOCIONES),
    SISTEMA("Sistema", CategoriaActividad.SESIONES);
}

/** Registro del historial de interacciones del sistema. */
data class Actividad(
    val id: Long,
    val fecha: Long,
    val tipo: TipoActividad,
    val descripcion: String,
    val pedidoId: Long?,
    val clienteId: Long?,
    val autor: String
)

data class Promocion(
    val id: Long = 0,
    val titulo: String,
    val descripcion: String,
    val descuento: Int,
    val activa: Boolean = true,
    val creadaEn: Long = 0
)

/** Datos del resumen de la pantalla principal. */
data class ResumenPizzeria(
    val totalClientes: Int,
    val pedidosActivos: Int,
    val pedidosEnCamino: Int,
    val entregados: Int,
    val ultimoCliente: String?,
    val repartidoresDisponibles: Int,
    val totalRepartidores: Int
) {
    companion object {
        fun calcular(clientes: List<Cliente>, pedidos: List<Pedido>, repartidores: List<Repartidor>) =
            ResumenPizzeria(
                totalClientes = clientes.size,
                pedidosActivos = pedidos.count { it.estado.activo },
                pedidosEnCamino = pedidos.count { it.estado == EstadoPedido.EN_CAMINO },
                entregados = pedidos.count { it.estado == EstadoPedido.ENTREGADO },
                ultimoCliente = clientes.maxByOrNull { it.registradoEn }?.nombre,
                repartidoresDisponibles = repartidores.count { it.disponible },
                totalRepartidores = repartidores.size
            )
    }
}
