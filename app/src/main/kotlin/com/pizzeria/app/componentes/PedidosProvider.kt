package com.pizzeria.app.componentes

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.idDesdeCodigo
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import com.pizzeria.utilidades.Formato

/**
 * CONTENT PROVIDER de pedidos (solo lectura), protegido con el permiso LEER_PEDIDOS:
 *  - content://com.pizzeria.app.provider/pedidos        -> todos los pedidos
 *  - content://com.pizzeria.app.provider/pedidos/P-001  -> un pedido
 */
class PedidosProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val contexto = context ?: throw IllegalStateException("Provider sin contexto")
        val repositorio = RepositorioPizzeria.obtener(contexto)
        val pedidos = when (uriMatcher.match(uri)) {
            CODIGO_PEDIDOS -> repositorio.pedidos.value
            CODIGO_PEDIDO -> {
                val id = uri.lastPathSegment?.let { idDesdeCodigo(it) }
                listOfNotNull(id?.let { repositorio.buscarPedido(it) })
            }
            else -> throw IllegalArgumentException("URI no soportada: $uri")
        }

        val columnas: Array<String> = projection?.let { arrayOf(*it) } ?: COLUMNAS
        val cursor = MatrixCursor(columnas, pedidos.size)
        pedidos.forEach { pedido -> cursor.addRow(columnas.map { valorDeColumna(pedido, it) }) }
        cursor.setNotificationUri(contexto.contentResolver, uri)
        return cursor
    }

    override fun getType(uri: Uri): String? = when (uriMatcher.match(uri)) {
        CODIGO_PEDIDOS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.pedido"
        CODIGO_PEDIDO -> "vnd.android.cursor.item/vnd.$AUTHORITY.pedido"
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("PedidosProvider es de solo lectura")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("PedidosProvider es de solo lectura")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("PedidosProvider es de solo lectura")

    private fun valorDeColumna(pedido: Pedido, columna: String): Any? = when (columna) {
        COLUMNA_ID -> pedido.id
        COLUMNA_CODIGO -> pedido.codigo
        COLUMNA_CLIENTE -> pedido.nombreCliente
        COLUMNA_PIZZA -> pedido.tipo.etiqueta
        COLUMNA_TAMANO -> pedido.tamano.etiqueta
        COLUMNA_INGREDIENTES -> pedido.ingredientes().joinToString()
        COLUMNA_CANTIDAD -> pedido.cantidad
        COLUMNA_ENTREGA -> pedido.entrega.etiqueta
        COLUMNA_DIRECCION -> pedido.direccion
        COLUMNA_ESTADO -> pedido.estado.etiqueta
        COLUMNA_TOTAL -> pedido.total
        COLUMNA_REPARTIDOR -> pedido.repartidor?.nombre
        COLUMNA_CREADO -> Formato.fechaHora(pedido.creadoEn)
        else -> throw IllegalArgumentException("Columna desconocida: $columna")
    }

    companion object {
        const val AUTHORITY = "com.pizzeria.app.provider"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/pedidos")

        const val COLUMNA_ID = "_id"
        const val COLUMNA_CODIGO = "codigo"
        const val COLUMNA_CLIENTE = "cliente"
        const val COLUMNA_PIZZA = "pizza"
        const val COLUMNA_TAMANO = "tamano"
        const val COLUMNA_INGREDIENTES = "ingredientes"
        const val COLUMNA_CANTIDAD = "cantidad"
        const val COLUMNA_ENTREGA = "entrega"
        const val COLUMNA_DIRECCION = "direccion"
        const val COLUMNA_ESTADO = "estado"
        const val COLUMNA_TOTAL = "total"
        const val COLUMNA_REPARTIDOR = "repartidor"
        const val COLUMNA_CREADO = "creado"

        val COLUMNAS = arrayOf(
            COLUMNA_ID, COLUMNA_CODIGO, COLUMNA_CLIENTE, COLUMNA_PIZZA, COLUMNA_TAMANO, COLUMNA_INGREDIENTES,
            COLUMNA_CANTIDAD, COLUMNA_ENTREGA, COLUMNA_DIRECCION, COLUMNA_ESTADO, COLUMNA_TOTAL,
            COLUMNA_REPARTIDOR, COLUMNA_CREADO
        )

        private const val CODIGO_PEDIDOS = 1
        private const val CODIGO_PEDIDO = 2

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "pedidos", CODIGO_PEDIDOS)
            addURI(AUTHORITY, "pedidos/*", CODIGO_PEDIDO)
        }
    }
}
