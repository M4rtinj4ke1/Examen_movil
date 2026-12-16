package com.example.evaluacion2

import com.example.evaluacion2.util.Validador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Pruebas de las reglas de validación (lógica pura, sin Android)
class ValidadorTest {

    @Test
    fun `nombre obligatorio, minimo y maximo`() {
        assertEquals("El nombre es obligatorio", Validador.nombre("  "))
        assertEquals("El nombre debe tener al menos 3 caracteres", Validador.nombre("Al"))
        assertEquals("El nombre no puede superar 80 caracteres", Validador.nombre("a".repeat(81)))
        assertNull(Validador.nombre("Ana Pérez"))
    }

    @Test
    fun `correo con formato valido`() {
        assertEquals("El correo es obligatorio", Validador.correo(""))
        assertEquals("El correo no es válido", Validador.correo("ana@"))
        assertEquals("El correo no es válido", Validador.correo("ana.agencia.cl"))
        assertNull(Validador.correo(" ana.perez@agencia.cl "))
    }

    @Test
    fun `clave nueva exige largo, mayuscula y numero`() {
        assertEquals("La contraseña es obligatoria", Validador.claveNueva(""))
        assertEquals(Validador.MENSAJE_CLAVE, Validador.claveNueva("Abc123"))      // corta
        assertEquals(Validador.MENSAJE_CLAVE, Validador.claveNueva("abcdefg1"))    // sin mayúscula
        assertEquals(Validador.MENSAJE_CLAVE, Validador.claveNueva("Abcdefgh"))    // sin número
        assertNull(Validador.claveNueva("Demo1234"))
    }

    @Test
    fun `clave ingresada solo exige que no este vacia`() {
        assertEquals("La contraseña es obligatoria", Validador.claveIngresada(""))
        assertNull(Validador.claveIngresada("x"))
    }

    @Test
    fun `confirmacion debe coincidir`() {
        assertEquals("Repite la contraseña", Validador.confirmacion("Demo1234", ""))
        assertEquals("Las contraseñas no coinciden", Validador.confirmacion("Demo1234", "Demo12345"))
        assertNull(Validador.confirmacion("Demo1234", "Demo1234"))
    }

    @Test
    fun `codigo de recuperacion de 6 digitos`() {
        assertEquals("El código es obligatorio", Validador.codigo(""))
        assertEquals("El código tiene 6 dígitos", Validador.codigo("12a456"))
        assertEquals("El código tiene 6 dígitos", Validador.codigo("12345"))
        assertNull(Validador.codigo("123456"))
    }

    @Test
    fun `campo obligatorio usa el mensaje recibido`() {
        assertEquals("Selecciona un área", Validador.obligatorio("", "Selecciona un área"))
        assertNull(Validador.obligatorio("Comercial", "Selecciona un área"))
    }

    @Test
    fun `fortaleza cuenta las reglas cumplidas`() {
        assertEquals(0, Validador.fortaleza("abc"))
        assertEquals(2, Validador.fortaleza("abcdefgH"))
        assertEquals(3, Validador.fortaleza("Demo1234"))
        assertEquals(4, Validador.fortaleza("Demo1234!"))
    }
}
