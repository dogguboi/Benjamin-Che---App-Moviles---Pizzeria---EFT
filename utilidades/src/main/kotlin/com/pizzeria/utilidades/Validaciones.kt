package com.pizzeria.utilidades

/**
 * Validaciones reutilizables de la pizzería (módulo de utilidades).
 * Usan expresiones regulares (Regex) y rangos (Ranges).
 */
object Validaciones {

    /** Cantidad permitida por producto: de 1 a 100 unidades. */
    val RANGO_CANTIDAD: IntRange = 1..100

    /** Largo máximo de las notas opcionales de un pedido. */
    const val LARGO_MAXIMO_NOTAS = 120

    // nombre@dominio.ext
    private val REGEX_CORREO =
        Regex("""^[\w.+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$""")

    // Caracteres permitidos al escribir un teléfono: dígitos, espacios, + ( ) . -
    private val REGEX_CARACTERES_TELEFONO = Regex("""^\+?[\d\s().-]+$""")

    // Nombre: empieza con letra; luego letras (con tildes), espacios, apóstrofo, punto o guion. 2 a 60 caracteres.
    private val REGEX_NOMBRE = Regex("""^\p{L}[\p{L}' .-]{1,59}$""")

    // Código de recuperación: exactamente 6 dígitos.
    private val REGEX_CODIGO = Regex("""^\d{6}$""")

    /** Largo mínimo de una contraseña. */
    const val LARGO_MINIMO_CONTRASENA = 8

    fun esCorreoValido(correo: String): Boolean = REGEX_CORREO.matches(correo.trim())

    /** Contraseña segura: al menos 8 caracteres, con letras y números. */
    fun esContrasenaSegura(contrasena: String): Boolean =
        contrasena.length >= LARGO_MINIMO_CONTRASENA &&
            contrasena.any { it.isLetter() } &&
            contrasena.any { it.isDigit() }

    fun esCodigoRecuperacion(codigo: String): Boolean = REGEX_CODIGO.matches(codigo.trim())

    fun esNombreValido(nombre: String): Boolean = REGEX_NOMBRE.matches(nombre.trim())

    /** Una dirección debe tener al menos 5 caracteres, con calle (letras) y número (dígitos). */
    fun esDireccionValida(direccion: String): Boolean {
        val texto = direccion.trim()
        return texto.length >= 5 && texto.any { it.isLetter() } && texto.any { it.isDigit() }
    }

    fun notasValidas(notas: String): Boolean = notas.length <= LARGO_MAXIMO_NOTAS

    fun cantidadValida(cantidad: Int): Boolean = cantidad in RANGO_CANTIDAD

    /**
     * Formatea un móvil chileno como +56 9 XXXX XXXX.
     * Acepta 9 dígitos (9XXXXXXXX, se asume [codigoPais]) u 11 dígitos (56 + 9 dígitos).
     * Devuelve null si el texto no es un teléfono válido.
     */
    fun formatearTelefono(entrada: String, codigoPais: String = "56"): String? {
        val texto = entrada.trim()
        if (!REGEX_CARACTERES_TELEFONO.matches(texto)) return null

        val digitos = texto.filter { it.isDigit() }
        val nacional = when (digitos.length) {
            9 -> digitos
            11 -> if (digitos.startsWith(codigoPais)) digitos.removePrefix(codigoPais) else return null
            else -> return null
        }
        if (!nacional.startsWith("9")) return null

        return "+$codigoPais ${nacional[0]} ${nacional.substring(1, 5)} ${nacional.substring(5)}"
    }
}
