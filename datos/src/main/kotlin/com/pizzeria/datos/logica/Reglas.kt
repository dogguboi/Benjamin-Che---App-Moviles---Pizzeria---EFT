package com.pizzeria.datos.logica

import com.pizzeria.datos.modelo.Repartidor

/** Política de inicio de sesión: tras 3 intentos fallidos, la cuenta se bloquea 30 segundos. */
object PoliticaAcceso {
    const val MAX_INTENTOS = 3
    const val BLOQUEO_MS = 30_000L
    const val VIGENCIA_CODIGO_MS = 5 * 60_000L
    const val MAX_INTENTOS_CODIGO = 3

    fun estaBloqueado(bloqueadoHasta: Long, ahora: Long): Boolean = ahora < bloqueadoHasta

    fun segundosRestantes(bloqueadoHasta: Long, ahora: Long): Long =
        ((bloqueadoHasta - ahora + 999) / 1000).coerceAtLeast(0)

    /** Devuelve (intentos acumulados, bloqueado hasta). Al llegar al máximo se bloquea y el contador vuelve a 0. */
    fun registrarFallo(intentosPrevios: Int, ahora: Long): Pair<Int, Long> {
        val intentos = intentosPrevios + 1
        return if (intentos >= MAX_INTENTOS) 0 to ahora + BLOQUEO_MS else intentos to 0L
    }
}

/** Tiempos del reparto y de los recordatorios automáticos (cortos para poder mostrarlos en una demostración). */
object Tiempos {
    /** Duración simulada de una entrega a domicilio. */
    const val ENTREGA_MS = 30_000L

    /** Cuando falta este tiempo o menos para la entrega, se avisa al cliente que su pedido está por llegar. */
    const val AVISO_POR_LLEGAR_MS = 10_000L

    /** Recordatorio si un pedido lleva más de este tiempo en preparación. */
    const val RECORDATORIO_PREPARACION_MS = 2 * 60_000L

    /** Recordatorio si un pedido a domicilio está listo y nadie lo despacha en este tiempo. */
    const val RECORDATORIO_LISTO_MS = 60_000L

    /** Cada cuántas entregas completadas recibe el cliente un beneficio de fidelización. */
    const val ENTREGAS_PARA_BENEFICIO = 3
}

/** Coordinación de entregas. */
object Despacho {
    /** El repartidor disponible más cercano al local, o null si todos están ocupados. */
    fun elegirRepartidor(repartidores: List<Repartidor>): Repartidor? =
        repartidores.filter { it.disponible }.minByOrNull { it.distanciaKm }

    /** Avance de la entrega entre 0 y 1 según el tiempo transcurrido desde la salida. */
    fun progreso(salidaEn: Long, ahora: Long): Float =
        ((ahora - salidaEn).toFloat() / Tiempos.ENTREGA_MS).coerceIn(0f, 1f)

    fun segundosParaLlegar(salidaEn: Long, ahora: Long): Long =
        ((salidaEn + Tiempos.ENTREGA_MS - ahora) / 1000).coerceAtLeast(0)
}
