package com.pizzeria.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas unitarias de las validaciones usadas en los formularios. */
class ValidacionesTest {

    @Test
    fun correoConFormatoCorrectoEsValido() {
        assertTrue(Validaciones.esCorreoValido("juan.perez@yahoo.com"))
        assertTrue(Validaciones.esCorreoValido(" kike@gmail.cl "))
    }

    @Test
    fun correoSinDominioOConDobleArrobaEsInvalido() {
        assertFalse(Validaciones.esCorreoValido("juan.perez@yahoo"))
        assertFalse(Validaciones.esCorreoValido("juan@@yahoo.com"))
        assertFalse(Validaciones.esCorreoValido("@yahoo.com"))
    }

    @Test
    fun telefonoMovilSeFormateaDeManeraUniforme() {
        assertEquals("+56 9 1234 5678", Validaciones.formatearTelefono("9 1234 5678"))
        assertEquals("+56 9 6696 6966", Validaciones.formatearTelefono("+56 966 966 966"))
        assertEquals("+56 9 8765 4321", Validaciones.formatearTelefono("56-9-8765-4321"))
    }

    @Test
    fun telefonoInvalidoDevuelveNull() {
        assertNull(Validaciones.formatearTelefono("12345"))
        assertNull(Validaciones.formatearTelefono("8 1234 5678"))
        assertNull(Validaciones.formatearTelefono("abc 9 1234 5678"))
    }

    @Test
    fun nombreAceptaTildesYRechazaNumeros() {
        assertTrue(Validaciones.esNombreValido("María José Núñez"))
        assertFalse(Validaciones.esNombreValido("J"))
        assertFalse(Validaciones.esNombreValido("Juan123"))
    }

    @Test
    fun direccionNecesitaCalleYNumero() {
        assertTrue(Validaciones.esDireccionValida("Los Aromos 245"))
        assertFalse(Validaciones.esDireccionValida("Los Aromos"))
        assertFalse(Validaciones.esDireccionValida("245"))
    }

    @Test
    fun cantidadDebeEstarEntreUnoYCien() {
        assertTrue(Validaciones.cantidadValida(1))
        assertTrue(Validaciones.cantidadValida(100))
        assertFalse(Validaciones.cantidadValida(0))
        assertFalse(Validaciones.cantidadValida(101))
    }

    @Test
    fun notasTienenUnLargoMaximo() {
        assertTrue(Validaciones.notasValidas("Sin cebolla, por favor"))
        assertFalse(Validaciones.notasValidas("x".repeat(Validaciones.LARGO_MAXIMO_NOTAS + 1)))
    }

    @Test
    fun formatoDePesosChilenos() {
        assertEquals("\$12.990", Formato.clp(12990))
    }
}
