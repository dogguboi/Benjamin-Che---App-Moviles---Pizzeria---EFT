package com.pizzeria.datos.modelo

/**
 * Ciclo de vida de un pedido:
 * EN_PREPARACION -> LISTO -> EN_CAMINO -> ENTREGADO (o LISTO -> ENTREGADO si se retira en el local),
 * o CANCELADO antes de salir a reparto.
 */
enum class EstadoPedido(val etiqueta: String) {
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    val puedeCancelarse: Boolean get() = this == EN_PREPARACION || this == LISTO
    val puedeEditarse: Boolean get() = this == EN_PREPARACION
    val puedeEliminarse: Boolean get() = this != EN_CAMINO
    val finalizado: Boolean get() = this == ENTREGADO || this == CANCELADO
    val activo: Boolean get() = !finalizado
}
