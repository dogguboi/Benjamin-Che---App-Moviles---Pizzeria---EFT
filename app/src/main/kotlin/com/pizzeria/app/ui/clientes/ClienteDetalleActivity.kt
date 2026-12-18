package com.pizzeria.app.ui.clientes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Ficha de un cliente con su historial de pedidos y de actividades. */
class ClienteDetalleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val clienteId = intent.getLongExtra(Navegacion.EXTRA_CLIENTE_ID, 0L)
        val contexto = this
        setContent {
            PizzeriaTheme {
                ClienteDetalleScreen(
                    clienteId = clienteId,
                    onAtras = { finish() },
                    onEditar = { Navegacion.abrirFormularioCliente(contexto, clienteId) },
                    onNuevoPedido = { Navegacion.abrirFormularioPedido(contexto, clienteId = clienteId) },
                    onAbrirPedido = { pedido -> Navegacion.abrirDetallePedido(contexto, pedido.id) },
                    onLlamar = { cliente -> Navegacion.llamar(contexto, cliente.telefono) },
                    onCorreo = { cliente ->
                        Navegacion.enviarCorreo(contexto, cliente.correo, "Saludos de la pizzería", "Hola ${cliente.nombre},\n\n")
                    }
                )
            }
        }
    }
}
