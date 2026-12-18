package com.pizzeria.app.componentes

import android.content.ContentResolver

/**
 * Lee los pedidos A TRAVÉS del Content Provider (igual que lo haría una app externa)
 * y los convierte en texto CSV para exportarlos.
 */
object ExportadorPedidos {

    data class Exportacion(val cantidad: Int, val csv: String)

    fun exportarCsv(resolver: ContentResolver): Exportacion {
        val filas = mutableListOf<String>()
        var cantidad = 0
        resolver.query(PedidosProvider.CONTENT_URI, null, null, null, null)?.use { cursor ->
            filas += cursor.columnNames.joinToString(",")
            while (cursor.moveToNext()) {
                filas += (0 until cursor.columnCount).joinToString(",") { columna ->
                    celda(cursor.getString(columna))
                }
                cantidad++
            }
        }
        return Exportacion(cantidad, filas.joinToString("\n"))
    }

    /** Encierra el valor entre comillas (los productos llevan comas) y escapa las comillas internas. */
    private fun celda(valor: String?): String = "\"" + (valor ?: "").replace("\"", "\"\"") + "\""
}
