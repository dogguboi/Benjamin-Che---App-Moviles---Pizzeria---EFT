package com.pizzeria.app.ui.pedidos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.Rol

/** Gestión de pedidos (solo personal autorizado). */
class PedidosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val resaltado = intent.getLongExtra(Navegacion.EXTRA_RESALTAR_PEDIDO, 0L)
        val contexto = this

        fun textoCompartir(pedido: Pedido) =
            pedido.textoParaCompartir() + "\nVer pedido: ${Navegacion.uriPedido(pedido.id)}"

        setContent {
            PizzeriaTheme {
                PedidosScreen(
                    pedidoResaltado = resaltado,
                    onAtras = { finish() },
                    onNuevoPedido = { Navegacion.abrirFormularioPedido(contexto) },
                    onAbrir = { pedido -> Navegacion.abrirDetallePedido(contexto, pedido.id) },
                    onEditar = { pedido -> Navegacion.abrirFormularioPedido(contexto, pedidoId = pedido.id) },
                    onCompartir = { pedido -> Navegacion.compartirTexto(contexto, "Pedido ${pedido.codigo}", textoCompartir(pedido)) },
                    onCorreo = { pedido ->
                        Navegacion.enviarCorreo(
                            contexto,
                            destinatario = pedido.cliente?.correo.orEmpty(),
                            asunto = "Tu pedido ${pedido.codigo}",
                            texto = "Hola ${pedido.nombreCliente},\n\n${textoCompartir(pedido)}"
                        )
                    },
                    onEnlace = { pedido -> Navegacion.abrirEnlacePedido(contexto, pedido.id) },
                    onExportar = { exportacion ->
                        Navegacion.compartirTexto(contexto, "Pedidos exportados (${exportacion.cantidad})", exportacion.csv)
                    }
                )
            }
        }
    }
}
