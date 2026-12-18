package com.pizzeria.datos.repositorio

/**
 * Resultado de una operación que puede fallar. En vez de lanzar excepciones hacia la interfaz,
 * el repositorio devuelve Exito (con el valor) o Error (con un mensaje claro para el usuario).
 */
sealed class Resultado<out T> {
    data class Exito<out T>(val valor: T) : Resultado<T>()
    data class Error(val mensaje: String) : Resultado<Nothing>()
}

/** Datos que ingresa el usuario en el formulario de pedido. */
data class DatosPedido(
    val clienteId: Long,
    val tipo: com.pizzeria.datos.modelo.TipoPizza,
    val tamano: com.pizzeria.datos.modelo.Tamano,
    val extras: List<String>,
    val cantidad: Int,
    val entrega: com.pizzeria.datos.modelo.PreferenciaEntrega,
    val direccion: String,
    val notas: String
)
