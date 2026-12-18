package com.pizzeria.app.sesion

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import com.pizzeria.app.ui.acceso.LoginActivity
import com.pizzeria.datos.modelo.Rol
import com.pizzeria.datos.modelo.Usuario
import com.pizzeria.datos.modelo.enumSeguro
import com.pizzeria.datos.repositorio.RepositorioPizzeria

/** Datos del usuario con sesión abierta (no incluye la contraseña). */
data class SesionActiva(
    val usuarioId: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val clienteId: Long?
)

/**
 * Sesión del usuario: se guarda en las preferencias privadas de la app (solo esta app puede leerlas),
 * para que no tenga que iniciar sesión cada vez que abre la aplicación.
 */
object Sesion {
    private const val ARCHIVO = "sesion"
    private const val CLAVE_ID = "usuario_id"
    private const val CLAVE_NOMBRE = "nombre"
    private const val CLAVE_CORREO = "correo"
    private const val CLAVE_ROL = "rol"
    private const val CLAVE_CLIENTE = "cliente_id"

    private fun preferencias(context: Context) =
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun guardar(context: Context, usuario: Usuario) {
        preferencias(context).edit()
            .putLong(CLAVE_ID, usuario.id)
            .putString(CLAVE_NOMBRE, usuario.nombre)
            .putString(CLAVE_CORREO, usuario.correo)
            .putString(CLAVE_ROL, usuario.rol.name)
            .putLong(CLAVE_CLIENTE, usuario.clienteId ?: -1L)
            .apply()
        RepositorioPizzeria.obtener(context).autorActual = usuario.nombre
    }

    fun actual(context: Context): SesionActiva? {
        val preferencias = preferencias(context)
        val id = preferencias.getLong(CLAVE_ID, -1L)
        if (id < 0) return null
        return SesionActiva(
            usuarioId = id,
            nombre = preferencias.getString(CLAVE_NOMBRE, null) ?: "Usuario",
            correo = preferencias.getString(CLAVE_CORREO, null) ?: "",
            rol = enumSeguro(preferencias.getString(CLAVE_ROL, null), Rol.CLIENTE),
            clienteId = preferencias.getLong(CLAVE_CLIENTE, -1L).takeIf { it > 0 }
        )
    }

    fun cerrar(context: Context) {
        preferencias(context).edit().clear().apply()
        RepositorioPizzeria.obtener(context).autorActual = "Sistema"
    }
}

/**
 * Protege una pantalla: si no hay sesión, o el rol no está permitido, vuelve al inicio de sesión.
 * Uso al comienzo de onCreate: `val sesion = exigirSesion(Rol.PERSONAL) ?: return`
 */
fun ComponentActivity.exigirSesion(vararg rolesPermitidos: Rol): SesionActiva? {
    val sesion = Sesion.actual(this)
    if (sesion == null || (rolesPermitidos.isNotEmpty() && sesion.rol !in rolesPermitidos)) {
        irAlLogin()
        return null
    }
    return sesion
}

/** Cierra la sesión y vuelve al inicio de sesión, borrando las pantallas anteriores. */
fun ComponentActivity.cerrarSesion() {
    Sesion.cerrar(this)
    irAlLogin()
}

private fun ComponentActivity.irAlLogin() {
    startActivity(
        Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
    finish()
}
