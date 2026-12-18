package com.pizzeria.app.ui.acceso

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.Sesion
import com.pizzeria.app.ui.componentes.PedirPermisoNotificaciones
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/**
 * Primera pantalla de la app. Si ya hay una sesión abierta, entra directo según el rol:
 * el personal autorizado va a la gestión y los clientes a su portal.
 */
class LoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sesion.actual(this)?.let { sesion ->
            entrar(sesion.rol)
            return
        }
        enableEdgeToEdge()
        setContent {
            PizzeriaTheme {
                PedirPermisoNotificaciones()
                LoginScreen(
                    onIngreso = { usuario -> entrar(usuario.rol) },
                    onRecuperar = { correo -> Navegacion.abrirRecuperacion(this@LoginActivity, correo) },
                    onRegistrarse = { Navegacion.abrirRegistro(this@LoginActivity) }
                )
            }
        }
    }

    private fun entrar(rol: Rol) {
        if (rol == Rol.PERSONAL) Navegacion.abrirInicioPersonal(this) else Navegacion.abrirPortalCliente(this)
        finish()
    }
}
