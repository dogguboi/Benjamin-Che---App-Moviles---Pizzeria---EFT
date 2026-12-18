package com.pizzeria.app.ui.acceso

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pizzeria.app.componentes.Notificaciones
import com.pizzeria.app.sesion.Sesion
import com.pizzeria.app.ui.BaseViewModel
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.Usuario
import com.pizzeria.datos.repositorio.Resultado

/** ViewModel del inicio de sesión, la recuperación de contraseña y el registro de clientes. */
class AccesoViewModel(aplicacion: Application) : BaseViewModel(aplicacion) {

    /** Usuario que acaba de ingresar: la pantalla navega según su rol. */
    var usuarioIngresado by mutableStateOf<Usuario?>(null)
        private set

    /** Pasos de la recuperación: 1 = pedir código, 2 = ingresar código y nueva contraseña, 3 = listo. */
    var pasoRecuperacion by mutableStateOf(1)
        private set

    /**
     * Si el usuario no permitió las notificaciones, el código no le llegaría. Solo en ese caso
     * se muestra en pantalla (modo demostración, ya que no hay un servidor de correo real).
     */
    var codigoDemostracion by mutableStateOf<String?>(null)
        private set

    fun iniciarSesion(correo: String, contrasena: String) = conProgreso("Verificando credenciales...") {
        when (val resultado = repositorio.iniciarSesion(correo, contrasena)) {
            is Resultado.Exito -> {
                Sesion.guardar(getApplication(), resultado.valor)
                usuarioIngresado = resultado.valor
            }
            is Resultado.Error -> error = resultado.mensaje
        }
    }

    fun solicitarCodigo(correo: String) = conProgreso("Enviando código...") {
        when (val resultado = repositorio.solicitarCodigoRecuperacion(correo)) {
            is Resultado.Exito -> {
                val aplicacion = getApplication<Application>()
                if (Notificaciones.puedeNotificar(aplicacion)) {
                    Notificaciones.codigoRecuperacion(aplicacion, correo.trim(), resultado.valor)
                    codigoDemostracion = null
                    avisar("Te enviamos un código de 6 dígitos. Revisa tus notificaciones.")
                } else {
                    codigoDemostracion = resultado.valor
                }
                pasoRecuperacion = 2
            }
            is Resultado.Error -> error = resultado.mensaje
        }
    }

    fun restablecer(correo: String, codigo: String, nueva: String, confirmacion: String) {
        if (nueva != confirmacion) {
            error = "Las contraseñas no coinciden"
            return
        }
        conProgreso("Actualizando contraseña...") {
            when (val resultado = repositorio.restablecerContrasena(correo, codigo, nueva)) {
                is Resultado.Exito -> {
                    codigoDemostracion = null
                    pasoRecuperacion = 3
                }
                is Resultado.Error -> error = resultado.mensaje
            }
        }
    }

    fun volverAPedirCodigo() {
        error = null
        pasoRecuperacion = 1
    }

    fun registrarCuenta(cliente: Cliente, contrasena: String, confirmacion: String) {
        if (contrasena != confirmacion) {
            error = "Las contraseñas no coinciden"
            return
        }
        conProgreso("Creando tu cuenta...") {
            when (val resultado = repositorio.registrarCuentaCliente(cliente, contrasena)) {
                is Resultado.Exito -> {
                    Sesion.guardar(getApplication(), resultado.valor)
                    usuarioIngresado = resultado.valor
                }
                is Resultado.Error -> error = resultado.mensaje
            }
        }
    }
}
