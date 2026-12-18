package com.pizzeria.utilidades

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Seguridad de contraseñas y códigos de recuperación.
 *
 * Las contraseñas NUNCA se guardan en texto plano: se guarda un hash PBKDF2 calculado con una
 * "sal" aleatoria distinta para cada usuario. Para validar un inicio de sesión se vuelve a calcular
 * el hash con la contraseña escrita y se compara en tiempo constante.
 */
object Seguridad {

    private const val ALGORITMO = "PBKDF2WithHmacSHA1"
    private const val ITERACIONES = 10_000
    private const val LARGO_CLAVE_BITS = 256
    private const val BYTES_SAL = 16

    private val aleatorio = SecureRandom()

    /** Sal aleatoria en hexadecimal (32 caracteres). */
    fun generarSal(): String {
        val bytes = ByteArray(BYTES_SAL)
        aleatorio.nextBytes(bytes)
        return bytes.aHex()
    }

    /** Hash PBKDF2 de [secreto] con la [sal] indicada, en hexadecimal. */
    fun hash(secreto: String, sal: String): String {
        val especificacion = PBEKeySpec(secreto.toCharArray(), sal.hexABytes(), ITERACIONES, LARGO_CLAVE_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).encoded.aHex()
        } finally {
            especificacion.clearPassword()
        }
    }

    /** Compara en tiempo constante (no revela cuántos caracteres coinciden). */
    fun verificar(secreto: String, sal: String, hashEsperado: String): Boolean =
        MessageDigest.isEqual(hash(secreto, sal).toByteArray(), hashEsperado.toByteArray())

    /** Código numérico de 6 dígitos para recuperar la contraseña. */
    fun generarCodigo(): String = (0 until 6).joinToString("") { aleatorio.nextInt(10).toString() }

    private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun String.hexABytes(): ByteArray =
        ByteArray(length / 2) { indice -> substring(indice * 2, indice * 2 + 2).toInt(16).toByte() }
}
