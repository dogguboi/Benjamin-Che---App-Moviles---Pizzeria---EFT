package com.pizzeria.app.ui.portal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.cerrarSesion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.componentes.PedirPermisoNotificaciones
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Portal del cliente: consulta sus pedidos, su historial y las promociones vigentes. */
class PortalClienteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sesion = exigirSesion(Rol.CLIENTE) ?: return
        val clienteId = sesion.clienteId
        if (clienteId == null) {
            // Cuenta de cliente sin ficha asociada: no hay nada que mostrar.
            cerrarSesion()
            return
        }
        enableEdgeToEdge()
        val contexto = this
        setContent {
            PizzeriaTheme {
                PedirPermisoNotificaciones()
                PortalClienteScreen(
                    clienteId = clienteId,
                    nombre = sesion.nombre,
                    onAbrirPedido = { pedido -> Navegacion.abrirDetallePedido(contexto, pedido.id) },
                    onCerrarSesion = { cerrarSesion() }
                )
            }
        }
    }
}
