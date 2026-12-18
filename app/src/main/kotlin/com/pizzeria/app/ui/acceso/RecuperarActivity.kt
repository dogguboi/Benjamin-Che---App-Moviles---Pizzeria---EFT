package com.pizzeria.app.ui.acceso

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.ui.theme.PizzeriaTheme

/** Recuperación de contraseña con un código temporal de 6 dígitos. */
class RecuperarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val correoInicial = intent.getStringExtra(Navegacion.EXTRA_CORREO).orEmpty()
        setContent {
            PizzeriaTheme {
                RecuperarScreen(correoInicial = correoInicial, onTerminar = { finish() })
            }
        }
    }
}
