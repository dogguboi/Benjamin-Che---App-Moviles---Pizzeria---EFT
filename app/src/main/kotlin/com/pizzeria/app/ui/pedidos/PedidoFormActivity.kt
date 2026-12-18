package com.pizzeria.app.ui.pedidos

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Formulario para crear (pedidoId = 0) o editar un pedido. */
class PedidoFormActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val pedidoId = intent.getLongExtra(Navegacion.EXTRA_PEDIDO_ID, 0L)
        val clienteId = intent.getLongExtra(Navegacion.EXTRA_CLIENTE_ID, 0L)
        val contexto = this
        setContent {
            PizzeriaTheme {
                PedidoFormScreen(
                    pedidoId = pedidoId,
                    clienteInicial = clienteId,
                    onAtras = { finish() },
                    onNuevoCliente = { Navegacion.abrirFormularioCliente(contexto) },
                    onGuardado = { pedido ->
                        val texto = if (pedidoId == 0L) "Pedido ${pedido.codigo} registrado" else "Pedido ${pedido.codigo} actualizado"
                        Toast.makeText(contexto, texto, Toast.LENGTH_SHORT).show()
                        if (pedidoId == 0L) Navegacion.abrirPedidos(contexto, resaltarPedido = pedido.id)
                        finish()
                    }
                )
            }
        }
    }
}
