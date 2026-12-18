package com.pizzeria.app.ui.clientes

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Formulario para crear (clienteId = 0) o editar un cliente. */
class ClienteFormActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val clienteId = intent.getLongExtra(Navegacion.EXTRA_CLIENTE_ID, 0L)
        val contexto = this
        setContent {
            PizzeriaTheme {
                ClienteFormScreen(
                    clienteId = clienteId,
                    onAtras = { finish() },
                    onGuardado = { cliente ->
                        val texto = if (clienteId == 0L) "${cliente.nombre} registrado" else "Datos de ${cliente.nombre} actualizados"
                        Toast.makeText(contexto, texto, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                )
            }
        }
    }
}
