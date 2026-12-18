package com.pizzeria.app.ui.historial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Historial de actividades de la pizzería (solo personal autorizado). */
class HistorialActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val contexto = this
        setContent {
            PizzeriaTheme {
                HistorialScreen(
                    onAtras = { finish() },
                    onAbrir = { actividad ->
                        val pedidoId = actividad.pedidoId
                        val clienteId = actividad.clienteId
                        when {
                            pedidoId != null -> Navegacion.abrirDetallePedido(contexto, pedidoId)
                            clienteId != null -> Navegacion.abrirDetalleCliente(contexto, clienteId)
                        }
                    }
                )
            }
        }
    }
}
