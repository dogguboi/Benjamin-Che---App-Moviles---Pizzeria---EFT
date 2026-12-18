package com.pizzeria.app.ui.clientes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Listado de clientes (solo personal autorizado). */
class ClientesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val contexto = this
        setContent {
            PizzeriaTheme {
                ClientesScreen(
                    onAtras = { finish() },
                    onNuevo = { Navegacion.abrirFormularioCliente(contexto) },
                    onAbrir = { cliente -> Navegacion.abrirDetalleCliente(contexto, cliente.id) },
                    onLlamar = { cliente -> Navegacion.llamar(contexto, cliente.telefono) }
                )
            }
        }
    }
}
