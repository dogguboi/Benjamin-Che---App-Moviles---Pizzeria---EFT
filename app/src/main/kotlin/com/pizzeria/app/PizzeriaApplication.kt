package com.pizzeria.app

import android.app.Application
import com.pizzeria.app.componentes.ConectividadReceiver
import com.pizzeria.app.componentes.Notificaciones
import com.pizzeria.app.componentes.PedidosProvider
import com.pizzeria.app.componentes.TipoRed
import com.pizzeria.app.componentes.VigilantePedidos
import com.pizzeria.app.sesion.Sesion
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/**
 * Se crea al iniciar el proceso de la app, antes que cualquier pantalla:
 *  - prepara la base de datos (datos iniciales la primera vez),
 *  - crea los canales de notificación,
 *  - registra el Broadcast Receiver de conectividad,
 *  - inicia los recordatorios automáticos de pedidos.
 */
class PizzeriaApplication : Application() {

    private val alcance = MainScope()

    override fun onCreate() {
        super.onCreate()
        val repositorio = RepositorioPizzeria.obtener(this)
        Sesion.actual(this)?.let { repositorio.autorActual = it.nombre }

        Notificaciones.crearCanales(this)
        repositorio.registrarEstadoRed(TipoRed.actual(this).descripcion)
        ConectividadReceiver.registrar(this)

        alcance.launch { repositorio.prepararDatosIniciales() }
        alcance.launch {
            repositorio.pedidos.collect { contentResolver.notifyChange(PedidosProvider.CONTENT_URI, null) }
        }
        VigilantePedidos.iniciar(this, alcance)
    }
}
