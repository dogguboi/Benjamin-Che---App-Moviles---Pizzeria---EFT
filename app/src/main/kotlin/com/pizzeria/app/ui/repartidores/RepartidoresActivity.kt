package com.pizzeria.app.ui.repartidores

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Repartidores y estado de las entregas en tiempo real (solo personal autorizado). */
class RepartidoresActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val contexto = this
        setContent {
            PizzeriaTheme {
                RepartidoresScreen(
                    onAtras = { finish() },
                    onAbrirPedido = { pedido -> Navegacion.abrirDetallePedido(contexto, pedido.id) },
                    onLlamar = { repartidor -> Navegacion.llamar(contexto, repartidor.telefono) }
                )
            }
        }
    }
}
