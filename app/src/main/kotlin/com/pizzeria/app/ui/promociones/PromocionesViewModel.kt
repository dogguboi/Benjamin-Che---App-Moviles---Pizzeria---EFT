package com.pizzeria.app.ui.promociones

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pizzeria.app.componentes.Notificaciones
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.modelo.Promocion
import kotlinx.coroutines.flow.StateFlow

/** Gestión de promociones: al crear o activar una, se notifica automáticamente a los clientes. */
class PromocionesViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    val promociones: StateFlow<List<Promocion>> = repositorio.promociones

    /** Aumenta cada vez que se crea una promoción, para que el formulario se limpie. */
    var creadas by mutableStateOf(0)
        private set

    fun crear(titulo: String, descripcion: String, descuento: Int?) = conProgreso("Creando promoción...") {
        if (descuento == null) {
            error = "Ingresa el descuento como número (1 a 90)"
            return@conProgreso
        }
        manejar(repositorio.crearPromocion(titulo, descripcion, descuento)) { promocion ->
            Notificaciones.promocion(getApplication(), promocion)
            creadas++
            avisar("Promoción creada y notificada")
        }
    }

    fun cambiarEstado(promocion: Promocion, activa: Boolean) = ejecutar {
        manejar(repositorio.cambiarEstadoPromocion(promocion.id, activa)) { actualizada ->
            // Condición: al reactivar una promoción se vuelve a avisar.
            if (actualizada.activa) Notificaciones.promocion(getApplication(), actualizada)
            avisar(if (actualizada.activa) "Promoción activada y notificada" else "Promoción pausada")
        }
    }

    fun notificar(promocion: Promocion) {
        Notificaciones.promocion(getApplication(), promocion)
        avisar("Notificación enviada")
    }

    fun eliminar(promocion: Promocion) = conProgreso("Eliminando promoción...") {
        manejar(repositorio.eliminarPromocion(promocion.id)) { avisar("Promoción eliminada") }
    }
}
