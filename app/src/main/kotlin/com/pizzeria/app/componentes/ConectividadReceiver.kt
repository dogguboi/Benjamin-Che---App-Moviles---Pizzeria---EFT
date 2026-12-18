package com.pizzeria.app.componentes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.pizzeria.datos.repositorio.RepositorioPizzeria

/**
 * BROADCAST RECEIVER de eventos del sistema.
 *
 * Su IntentFilter escucha dos eventos:
 *  - Cambios de conectividad (CONNECTIVITY_ACTION): al conectarse a una red Wi-Fi sincroniza
 *    los pedidos y muestra una alerta (Toast + notificación).
 *  - Modo avión (ACTION_AIRPLANE_MODE_CHANGED): avisa que la sincronización queda en pausa.
 *
 * Se registra en tiempo de ejecución desde PizzeriaApplication (registro dinámico) porque, desde
 * Android 7, el sistema ya no entrega CONNECTIVITY_ACTION a receptores declarados en el manifest.
 */
class ConectividadReceiver : BroadcastReceiver() {

    /** ¿Había Wi-Fi en el último evento? Sirve para detectar el momento exacto en que se conecta. */
    private var habiaWifi = false

    override fun onReceive(context: Context, intent: Intent) {
        @Suppress("DEPRECATION")
        when (intent.action) {
            ConnectivityManager.CONNECTIVITY_ACTION -> alCambiarConectividad(context)
            Intent.ACTION_AIRPLANE_MODE_CHANGED ->
                alCambiarModoAvion(context, intent.getBooleanExtra("state", false))
        }
    }

    private fun alCambiarConectividad(context: Context) {
        val repositorio = RepositorioPizzeria.obtener(context)
        val red = TipoRed.actual(context)
        repositorio.registrarEstadoRed(red.descripcion)

        val seConectoAWifi = red == TipoRed.WIFI && !habiaWifi
        habiaWifi = red == TipoRed.WIFI

        // CONNECTIVITY_ACTION es "sticky": al registrarse llega un primer aviso con el estado actual,
        // que no corresponde a una conexión nueva.
        if (isInitialStickyBroadcast || !seConectoAWifi) return

        val sincronizados = repositorio.registrarSincronizacion()
        Toast.makeText(
            context,
            "Wi-Fi conectado: $sincronizados pedidos activos sincronizados",
            Toast.LENGTH_LONG
        ).show()
        Notificaciones.wifiConectado(context, sincronizados)
    }

    private fun alCambiarModoAvion(context: Context, activado: Boolean) {
        val repositorio = RepositorioPizzeria.obtener(context)
        val mensaje = if (activado) {
            repositorio.registrarEstadoRed("Modo avión")
            "Modo avión activado: los pedidos se sincronizarán al volver la conexión"
        } else {
            "Modo avión desactivado"
        }
        Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
    }

    companion object {
        /** IntentFilter con los eventos específicos que escucha este receptor. */
        @Suppress("DEPRECATION")
        fun crearFiltro() = IntentFilter().apply {
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }

        /** Registra el receptor mientras la aplicación esté en ejecución (también en segundo plano). */
        fun registrar(context: Context): ConectividadReceiver {
            val receptor = ConectividadReceiver().apply {
                habiaWifi = TipoRed.actual(context) == TipoRed.WIFI
            }
            ContextCompat.registerReceiver(context, receptor, crearFiltro(), ContextCompat.RECEIVER_NOT_EXPORTED)
            return receptor
        }
    }
}

/** Tipo de red activa, consultado con ConnectivityManager. */
enum class TipoRed(val descripcion: String) {
    WIFI("Wi-Fi"),
    DATOS_MOVILES("Datos móviles"),
    OTRA("Conectado"),
    SIN_CONEXION("Sin conexión");

    companion object {
        @Suppress("DEPRECATION")
        fun actual(context: Context): TipoRed {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val capacidades = manager.getNetworkCapabilities(manager.activeNetwork) ?: return SIN_CONEXION
                return when {
                    capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> WIFI
                    capacidades.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> DATOS_MOVILES
                    else -> OTRA
                }
            }
            val info = manager.activeNetworkInfo ?: return SIN_CONEXION
            if (!info.isConnected) return SIN_CONEXION
            return when (info.type) {
                ConnectivityManager.TYPE_WIFI -> WIFI
                ConnectivityManager.TYPE_MOBILE -> DATOS_MOVILES
                else -> OTRA
            }
        }
    }
}
