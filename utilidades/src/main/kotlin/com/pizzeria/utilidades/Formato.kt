package com.pizzeria.utilidades

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Utilidades de formato para mostrar datos en pantalla. */
object Formato {
    private val LOCALE_CL: Locale = Locale.forLanguageTag("es-CL")

    /** 12990 -> $12.990 */
    fun clp(valor: Int): String = "\$" + String.format(LOCALE_CL, "%,d", valor)

    /** 1734187200000 -> 14/12 12:40 */
    fun fechaHora(milisegundos: Long): String =
        SimpleDateFormat("dd/MM HH:mm", LOCALE_CL).format(Date(milisegundos))

    /** 1734187200000 -> 12:40:05 */
    fun hora(milisegundos: Long): String =
        SimpleDateFormat("HH:mm:ss", LOCALE_CL).format(Date(milisegundos))

    /** 75 -> "1 min 15 s" */
    fun duracion(segundos: Long): String {
        val total = segundos.coerceAtLeast(0)
        return if (total >= 60) "${total / 60} min ${total % 60} s" else "$total s"
    }
}
