package com.pizzeria.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.sesion.cerrarSesion
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.componentes.PedirPermisoNotificaciones
import com.pizzeria.app.ui.inicio.InicioScreen
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Pantalla principal del PERSONAL AUTORIZADO (protegida: exige sesión con rol de personal). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sesion = exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        val contexto = this
        setContent {
            PizzeriaTheme {
                PedirPermisoNotificaciones()
                InicioScreen(
                    nombreUsuario = sesion.nombre,
                    onNuevoPedido = { Navegacion.abrirFormularioPedido(contexto) },
                    onPedidos = { Navegacion.abrirPedidos(contexto) },
                    onClientes = { Navegacion.abrirClientes(contexto) },
                    onRepartidores = { Navegacion.abrirRepartidores(contexto) },
                    onHistorial = { Navegacion.abrirHistorial(contexto) },
                    onPromociones = { Navegacion.abrirPromociones(contexto) },
                    onAbrirPedido = { id -> Navegacion.abrirDetallePedido(contexto, id) },
                    onProbarEnlace = { id -> Navegacion.abrirEnlacePedido(contexto, id) },
                    onCerrarSesion = { cerrarSesion() }
                )
            }
        }
    }
}
