package com.pizzeria.datos.logica

import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.modelo.Tamano
import com.pizzeria.datos.modelo.TipoPizza
import kotlin.math.roundToInt

/**
 * Cálculo del valor de un pedido:
 *  precio unitario = precio base del tipo x factor del tamaño (redondeado a la decena) + $1.000 por ingrediente extra
 *  subtotal        = precio unitario x cantidad
 *  descuento       = 10% del subtotal si se piden MÁS de 3 pizzas
 *  total           = subtotal - descuento + costo de entrega
 */
object Precios {
    const val PRECIO_INGREDIENTE_EXTRA = 1000
    const val PIZZAS_PARA_DESCUENTO = 3
    const val PORCENTAJE_DESCUENTO = 10

    fun precioUnitario(tipo: TipoPizza, tamano: Tamano, cantidadExtras: Int): Int {
        val base = (tipo.precioBase * tamano.factor / 10.0).roundToInt() * 10
        return base + cantidadExtras * PRECIO_INGREDIENTE_EXTRA
    }

    fun subtotal(tipo: TipoPizza, tamano: Tamano, cantidadExtras: Int, cantidad: Int): Int =
        precioUnitario(tipo, tamano, cantidadExtras) * cantidad

    fun descuento(tipo: TipoPizza, tamano: Tamano, cantidadExtras: Int, cantidad: Int): Int =
        if (cantidad > PIZZAS_PARA_DESCUENTO) {
            subtotal(tipo, tamano, cantidadExtras, cantidad) * PORCENTAJE_DESCUENTO / 100
        } else {
            0
        }

    fun total(
        tipo: TipoPizza,
        tamano: Tamano,
        cantidadExtras: Int,
        cantidad: Int,
        entrega: PreferenciaEntrega
    ): Int = subtotal(tipo, tamano, cantidadExtras, cantidad) -
        descuento(tipo, tamano, cantidadExtras, cantidad) + entrega.costo
}
