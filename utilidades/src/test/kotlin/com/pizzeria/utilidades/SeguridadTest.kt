package com.pizzeria.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del cifrado de contraseñas y de los códigos de recuperación. */
class SeguridadTest {

    @Test
    fun laContrasenaCorrectaSeVerificaYLaIncorrectaNo() {
        val sal = Seguridad.generarSal()
        val hash = Seguridad.hash("Pizza2026", sal)
        assertTrue(Seguridad.verificar("Pizza2026", sal, hash))
        assertFalse(Seguridad.verificar("pizza2026", sal, hash))
        assertFalse(Seguridad.verificar("", sal, hash))
    }

    @Test
    fun elHashNoContieneLaContrasenaYCambiaConLaSal() {
        val hash1 = Seguridad.hash("Pizza2026", Seguridad.generarSal())
        val hash2 = Seguridad.hash("Pizza2026", Seguridad.generarSal())
        assertFalse(hash1.contains("Pizza2026"))
        assertNotEquals(hash1, hash2)
        assertEquals(64, hash1.length)
    }

    @Test
    fun elCodigoDeRecuperacionTieneSeisDigitos() {
        repeat(20) {
            val codigo = Seguridad.generarCodigo()
            assertTrue(Validaciones.esCodigoRecuperacion(codigo))
        }
    }

    @Test
    fun contrasenaSeguraNecesitaOchoCaracteresConLetrasYNumeros() {
        assertTrue(Validaciones.esContrasenaSegura("Pizza2026"))
        assertFalse(Validaciones.esContrasenaSegura("Pizza26"))
        assertFalse(Validaciones.esContrasenaSegura("soloLetras"))
        assertFalse(Validaciones.esContrasenaSegura("12345678"))
    }

    @Test
    fun formatoDeDuracion() {
        assertEquals("45 s", Formato.duracion(45))
        assertEquals("1 min 15 s", Formato.duracion(75))
        assertEquals("0 s", Formato.duracion(-3))
    }
}
