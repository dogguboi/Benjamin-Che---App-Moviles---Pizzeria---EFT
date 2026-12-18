package com.pizzeria.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import com.pizzeria.datos.repositorio.Resultado
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.launch

/**
 * Base de los ViewModel (MVVM): la capa de presentación nunca habla con la base de datos directamente,
 * sino con el repositorio. Aquí se centraliza:
 *  - el indicador de progreso de las operaciones,
 *  - los mensajes para el usuario (Snackbar),
 *  - el manejo de errores: cualquier excepción inesperada se muestra como mensaje y no cierra la app.
 */
abstract class BaseViewModel(aplicacion: Application) : AndroidViewModel(aplicacion) {

    protected val repositorio: RepositorioPizzeria = RepositorioPizzeria.obtener(aplicacion)

    var cargando by mutableStateOf(false)
        private set

    var mensajeCarga by mutableStateOf("")
        private set

    var mensajeUsuario by mutableStateOf<String?>(null)
        private set

    /** Último error de la pantalla (por ejemplo, para mostrarlo bajo un formulario). */
    var error by mutableStateOf<String?>(null)
        protected set

    /** Red de seguridad: si algo falla sin control dentro de una corrutina, se informa sin cerrar la app. */
    private val manejadorDeErrores = CoroutineExceptionHandler { _, excepcion ->
        cargando = false
        avisar("Ocurrió un error inesperado: ${excepcion.message ?: excepcion.javaClass.simpleName}")
    }

    fun mensajeMostrado() {
        mensajeUsuario = null
    }

    fun limpiarError() {
        error = null
    }

    protected fun avisar(mensaje: String) {
        mensajeUsuario = mensaje
    }

    /** Ejecuta [bloque] mostrando el progreso. Ignora la orden si ya hay otra operación en curso. */
    protected fun conProgreso(mensaje: String, bloque: suspend () -> Unit) {
        if (cargando) return
        viewModelScope.launch(manejadorDeErrores) {
            cargando = true
            mensajeCarga = mensaje
            error = null
            try {
                bloque()
            } finally {
                cargando = false
            }
        }
    }

    /** Lanza una corrutina protegida, sin indicador de progreso. */
    protected fun ejecutar(bloque: suspend () -> Unit) {
        viewModelScope.launch(manejadorDeErrores) { bloque() }
    }

    /** Si el resultado es un error, lo muestra como aviso; si es éxito, ejecuta [alExito]. */
    protected suspend fun <T> manejar(resultado: Resultado<T>, alExito: suspend (T) -> Unit) {
        when (resultado) {
            is Resultado.Exito -> alExito(resultado.valor)
            is Resultado.Error -> avisar(resultado.mensaje)
        }
    }
}
