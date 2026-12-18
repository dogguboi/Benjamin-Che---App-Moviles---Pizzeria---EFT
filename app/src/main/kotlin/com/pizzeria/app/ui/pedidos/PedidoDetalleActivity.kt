package com.pizzeria.app.ui.pedidos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol
import com.pizzeria.datos.modelo.idDesdeCodigo

/**
 * Detalle de un pedido. Se abre desde la app, desde una notificación o desde un ENLACE EXTERNO
 * gracias al Intent Filter (pizzeria://pedido/P-003). Exige sesión: el personal ve cualquier
 * pedido con sus acciones; un cliente solo puede ver los suyos.
 */
class PedidoDetalleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sesion = exigirSesion() ?: return
        enableEdgeToEdge()

        val enlace = intent?.data
        val pedidoId = enlace?.takeIf { it.host == Navegacion.HOST_PEDIDO }?.lastPathSegment?.let { idDesdeCodigo(it) }
            ?: intent.getLongExtra(Navegacion.EXTRA_PEDIDO_ID, 0L)
        val esPersonal = sesion.rol == Rol.PERSONAL
        val contexto = this

        setContent {
            PizzeriaTheme {
                PedidoDetalleScreen(
                    pedidoId = pedidoId,
                    enlace = enlace?.toString(),
                    esPersonal = esPersonal,
                    clientePermitido = sesion.clienteId,
                    onAtras = { finish() },
                    onEditar = { Navegacion.abrirFormularioPedido(contexto, pedidoId = pedidoId) },
                    onVerCliente = { clienteId -> if (esPersonal) Navegacion.abrirDetalleCliente(contexto, clienteId) },
                    onCompartir = { pedido ->
                        Navegacion.compartirTexto(contexto, "Pedido ${pedido.codigo}", pedido.textoParaCompartir())
                    }
                )
            }
        }
    }
}
