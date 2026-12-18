package com.pizzeria.app.navegacion

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.pizzeria.app.MainActivity
import com.pizzeria.app.ui.acceso.RecuperarActivity
import com.pizzeria.app.ui.acceso.RegistroActivity
import com.pizzeria.app.ui.clientes.ClienteDetalleActivity
import com.pizzeria.app.ui.clientes.ClienteFormActivity
import com.pizzeria.app.ui.clientes.ClientesActivity
import com.pizzeria.app.ui.historial.HistorialActivity
import com.pizzeria.app.ui.pedidos.PedidoDetalleActivity
import com.pizzeria.app.ui.pedidos.PedidoFormActivity
import com.pizzeria.app.ui.pedidos.PedidosActivity
import com.pizzeria.app.ui.portal.PortalClienteActivity
import com.pizzeria.app.ui.promociones.PromocionesActivity
import com.pizzeria.app.ui.repartidores.RepartidoresActivity
import com.pizzeria.datos.modelo.codigoPedido

/**
 * Todos los Intents de la aplicación en un solo lugar.
 * - EXPLÍCITOS: indican la Activity exacta de destino (navegación interna).
 * - IMPLÍCITOS: describen una acción (compartir, correo, llamar, abrir un enlace) y Android elige la app.
 */
object Navegacion {

    /** Enlace de un pedido: pizzeria://pedido/P-003 (lo atiende el Intent Filter de PedidoDetalleActivity). */
    const val ESQUEMA = "pizzeria"
    const val HOST_PEDIDO = "pedido"

    const val EXTRA_PEDIDO_ID = "com.pizzeria.app.extra.PEDIDO_ID"
    const val EXTRA_CLIENTE_ID = "com.pizzeria.app.extra.CLIENTE_ID"
    const val EXTRA_CORREO = "com.pizzeria.app.extra.CORREO"
    const val EXTRA_RESALTAR_PEDIDO = "com.pizzeria.app.extra.RESALTAR_PEDIDO"

    fun uriPedido(idPedido: Long): Uri =
        Uri.Builder().scheme(ESQUEMA).authority(HOST_PEDIDO).appendPath(codigoPedido(idPedido)).build()

    // ------------------------------------------------------------------
    // Intents EXPLÍCITOS
    // ------------------------------------------------------------------

    private fun limpiarPila(intent: Intent): Intent =
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

    fun abrirInicioPersonal(context: Context) {
        context.startActivity(limpiarPila(Intent(context, MainActivity::class.java)))
    }

    fun abrirPortalCliente(context: Context) {
        context.startActivity(limpiarPila(Intent(context, PortalClienteActivity::class.java)))
    }

    fun abrirRecuperacion(context: Context, correo: String) {
        context.startActivity(Intent(context, RecuperarActivity::class.java).putExtra(EXTRA_CORREO, correo))
    }

    fun abrirRegistro(context: Context) {
        context.startActivity(Intent(context, RegistroActivity::class.java))
    }

    fun abrirPedidos(context: Context, resaltarPedido: Long = 0) {
        context.startActivity(Intent(context, PedidosActivity::class.java).putExtra(EXTRA_RESALTAR_PEDIDO, resaltarPedido))
    }

    /** Formulario de pedido: [pedidoId] = 0 para uno nuevo; [clienteId] preselecciona un cliente. */
    fun abrirFormularioPedido(context: Context, pedidoId: Long = 0, clienteId: Long = 0) {
        context.startActivity(
            Intent(context, PedidoFormActivity::class.java)
                .putExtra(EXTRA_PEDIDO_ID, pedidoId)
                .putExtra(EXTRA_CLIENTE_ID, clienteId)
        )
    }

    fun abrirDetallePedido(context: Context, pedidoId: Long) {
        context.startActivity(intentDetallePedido(context, pedidoId))
    }

    /** Intent explícito hacia el detalle (lo usan también las notificaciones). */
    fun intentDetallePedido(context: Context, pedidoId: Long): Intent =
        Intent(context, PedidoDetalleActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(uriPedido(pedidoId))

    fun abrirClientes(context: Context) {
        context.startActivity(Intent(context, ClientesActivity::class.java))
    }

    fun abrirFormularioCliente(context: Context, clienteId: Long = 0) {
        context.startActivity(Intent(context, ClienteFormActivity::class.java).putExtra(EXTRA_CLIENTE_ID, clienteId))
    }

    fun abrirDetalleCliente(context: Context, clienteId: Long) {
        context.startActivity(Intent(context, ClienteDetalleActivity::class.java).putExtra(EXTRA_CLIENTE_ID, clienteId))
    }

    fun abrirRepartidores(context: Context) {
        context.startActivity(Intent(context, RepartidoresActivity::class.java))
    }

    fun abrirHistorial(context: Context) {
        context.startActivity(Intent(context, HistorialActivity::class.java))
    }

    fun abrirPromociones(context: Context) {
        context.startActivity(Intent(context, PromocionesActivity::class.java))
    }

    // ------------------------------------------------------------------
    // Intents IMPLÍCITOS
    // ------------------------------------------------------------------

    /** Abre pizzeria://pedido/P-xxx: Android busca qué app lo atiende (nuestro Intent Filter). */
    fun abrirEnlacePedido(context: Context, pedidoId: Long) {
        iniciar(context, Intent(Intent.ACTION_VIEW, uriPedido(pedidoId)), "No hay una aplicación para abrir el enlace")
    }

    fun compartirTexto(context: Context, asunto: String, texto: String) {
        val envio = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, asunto)
            .putExtra(Intent.EXTRA_TEXT, texto)
        iniciar(context, Intent.createChooser(envio, "Compartir con..."), "No hay aplicaciones para compartir")
    }

    fun enviarCorreo(context: Context, destinatario: String, asunto: String, texto: String) {
        val correo = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(destinatario))
            .putExtra(Intent.EXTRA_SUBJECT, asunto)
            .putExtra(Intent.EXTRA_TEXT, texto)
        iniciar(context, correo, "No hay una aplicación de correo instalada")
    }

    fun llamar(context: Context, telefono: String) {
        val numero = telefono.filter { it.isDigit() || it == '+' }
        iniciar(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numero")), "No hay una aplicación de teléfono")
    }

    private fun iniciar(context: Context, intent: Intent, mensajeSiFalla: String) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, mensajeSiFalla, Toast.LENGTH_LONG).show()
        }
    }
}
