package com.pizzeria.app.ui.acceso

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.ui.theme.PizzeriaTheme

/** Registro de una cuenta de cliente; al terminar entra directo a su portal. */
class RegistroActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaTheme {
                RegistroScreen(
                    onAtras = { finish() },
                    onRegistrado = {
                        Navegacion.abrirPortalCliente(this@RegistroActivity)
                        finish()
                    }
                )
            }
        }
    }
}
