package com.pizzeria.app.ui.promociones

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pizzeria.app.sesion.exigirSesion
import com.pizzeria.app.ui.theme.PizzeriaTheme
import com.pizzeria.datos.modelo.Rol

/** Promociones (solo personal autorizado; los clientes las ven en su portal). */
class PromocionesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exigirSesion(Rol.PERSONAL) ?: return
        enableEdgeToEdge()
        setContent {
            PizzeriaTheme {
                PromocionesScreen(onAtras = { finish() })
            }
        }
    }
}
