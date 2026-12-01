package com.univalle.clasificados.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias de las validaciones de los formularios (HU-22 · Pruebas unitarias de
 * validaciones; RNF-18). Revisan el objeto [Validador] con casos válidos e inválidos de:
 * - Registro (RF-04): nombre, correo, contraseña y confirmación.
 * - Inicio de sesión (RF-07): correo y contraseña obligatoria.
 * - Publicar, paso 2 (RF-23): título, descripción y precio.
 * - Filtros (RF-19): rango de precios.
 *
 * Un caso válido devuelve `null`; uno inválido devuelve el mensaje exacto de la sección 1.5 de la
 * guía. Se ejecutan sin emulador con `./gradlew test`.
 */
class ValidadorTest {

    // --- Registro e inicio de sesión (HU-04 y HU-05) ---

    /** RF-04 (a): un nombre con texto es válido. */
    @Test
    fun nombre_valido() {
        assertNull(Validador.validarNombre("Ana Gómez"))
    }

    /** RF-04 (a): el nombre vacío o con solo espacios muestra «El nombre es obligatorio». */
    @Test
    fun nombre_vacio_esInvalido() {
        assertEquals(Validador.NOMBRE_OBLIGATORIO, Validador.validarNombre(""))
        assertEquals(Validador.NOMBRE_OBLIGATORIO, Validador.validarNombre("   "))
    }

    /** RF-04 (b) y RF-07: correos con formato usuario@dominio.ext son válidos. */
    @Test
    fun correo_valido() {
        assertNull(Validador.validarCorreo("ana@mail.com"))
        assertNull(Validador.validarCorreo("oscar.jimenez@correounivalle.edu.co"))
        // Los espacios al principio y al final no cuentan.
        assertNull(Validador.validarCorreo("  ana@mail.com "))
    }

    /** RF-04 (b) y RF-07: sin «@», sin extensión, con espacios o vacío muestra «Ingresa un correo válido». */
    @Test
    fun correo_sinFormato_esInvalido() {
        assertEquals(Validador.CORREO_INVALIDO, Validador.validarCorreo("anamail.com"))
        assertEquals(Validador.CORREO_INVALIDO, Validador.validarCorreo("ana@mail"))
        assertEquals(Validador.CORREO_INVALIDO, Validador.validarCorreo("@mail.com"))
        assertEquals(Validador.CORREO_INVALIDO, Validador.validarCorreo("ana gomez@mail.com"))
        assertEquals(Validador.CORREO_INVALIDO, Validador.validarCorreo(""))
    }

    /** RF-04 (c) y RN-03: 6 o más caracteres es válido. */
    @Test
    fun contrasena_deSeisOMas_esValida() {
        assertNull(Validador.validarContrasena("123456"))
        assertNull(Validador.validarContrasena("una contraseña larga"))
    }

    /** RF-04 (c): con 5 caracteres o vacía muestra «La contraseña debe tener al menos 6 caracteres». */
    @Test
    fun contrasena_corta_esInvalida() {
        assertEquals(Validador.CONTRASENA_CORTA, Validador.validarContrasena("12345"))
        assertEquals(Validador.CONTRASENA_CORTA, Validador.validarContrasena(""))
    }

    /** RF-07: en Inicio de sesión cualquier contraseña escrita pasa (Firebase decide si es correcta). */
    @Test
    fun contrasenaObligatoria_escrita_esValida() {
        assertNull(Validador.validarContrasenaObligatoria("secreto"))
        assertNull(Validador.validarContrasenaObligatoria("1"))
    }

    /** RF-07: la contraseña vacía muestra «La contraseña es obligatoria». */
    @Test
    fun contrasenaObligatoria_vacia_esInvalida() {
        assertEquals(Validador.CONTRASENA_OBLIGATORIA, Validador.validarContrasenaObligatoria(""))
    }

    /** RF-04 (d): la confirmación igual a la contraseña es válida. */
    @Test
    fun confirmacion_igual_esValida() {
        assertNull(Validador.validarConfirmacion("secreto1", "secreto1"))
    }

    /** RF-04 (d): una confirmación distinta (también por mayúsculas) muestra «Las contraseñas no coinciden». */
    @Test
    fun confirmacion_distinta_esInvalida() {
        assertEquals(Validador.CONTRASENAS_NO_COINCIDEN, Validador.validarConfirmacion("secreto1", "secreto2"))
        assertEquals(Validador.CONTRASENAS_NO_COINCIDEN, Validador.validarConfirmacion("secreto1", "Secreto1"))
        assertEquals(Validador.CONTRASENAS_NO_COINCIDEN, Validador.validarConfirmacion("secreto1", ""))
    }

    // --- Publicar, paso 2 · Detalles (HU-12) ---

    /** RF-23 (a) y RN-08: un título de exactamente 10 caracteres es válido. */
    @Test
    fun titulo_deDiezCaracteres_esValido() {
        assertNull(Validador.validarTitulo("Bicicleta!")) // 10 caracteres
        assertNull(Validador.validarTitulo("Apartamento en Tuluá"))
    }

    /** RF-23 (a): con 9 caracteres (o 9 rodeados de espacios) muestra «El título debe tener al menos 10 caracteres». */
    @Test
    fun titulo_deNueveCaracteres_esInvalido() {
        assertEquals(Validador.TITULO_CORTO, Validador.validarTitulo("Bicicleta")) // 9 caracteres
        assertEquals(Validador.TITULO_CORTO, Validador.validarTitulo("  Bicicleta  "))
    }

    /** RF-23 (a): el título vacío o con solo espacios muestra «El título es obligatorio». */
    @Test
    fun titulo_vacio_esInvalido() {
        assertEquals(Validador.TITULO_OBLIGATORIO, Validador.validarTitulo(""))
        assertEquals(Validador.TITULO_OBLIGATORIO, Validador.validarTitulo("    "))
    }

    /** RF-23 (b) y RN-08: una descripción de exactamente 20 caracteres es válida. */
    @Test
    fun descripcion_deVeinteCaracteres_esValida() {
        assertNull(Validador.validarDescripcion("a".repeat(20)))
        assertNull(Validador.validarDescripcion("Bicicleta en buen estado, poco uso."))
    }

    /** RF-23 (b): con 19 caracteres muestra «La descripción debe tener al menos 20 caracteres». */
    @Test
    fun descripcion_deDiecinueveCaracteres_esInvalida() {
        assertEquals(Validador.DESCRIPCION_CORTA, Validador.validarDescripcion("a".repeat(19)))
    }

    /** RF-23 (b): la descripción vacía o con solo espacios muestra «La descripción es obligatoria». */
    @Test
    fun descripcion_vacia_esInvalida() {
        assertEquals(Validador.DESCRIPCION_OBLIGATORIA, Validador.validarDescripcion(""))
        assertEquals(Validador.DESCRIPCION_OBLIGATORIA, Validador.validarDescripcion("   "))
    }

    /** RF-23 (c) y RN-09: «0» (gratis), un número normal y el máximo de 10 dígitos son válidos. */
    @Test
    fun precio_enteroMayorOIgualACero_esValido() {
        assertNull(Validador.validarPrecio("0"))
        assertNull(Validador.validarPrecio("150000"))
        assertNull(Validador.validarPrecio("9999999999"))
    }

    /**
     * RF-23 (c) y RN-09: vacío, con texto («A convenir»), con decimales, negativo o con más de
     * 10 dígitos muestra «Indica un precio o escribe '0' si es gratis».
     */
    @Test
    fun precio_vacioOConTexto_esInvalido() {
        assertEquals(Validador.PRECIO_OBLIGATORIO, Validador.validarPrecio(""))
        assertEquals(Validador.PRECIO_OBLIGATORIO, Validador.validarPrecio("A convenir"))
        assertEquals(Validador.PRECIO_OBLIGATORIO, Validador.validarPrecio("1500.50"))
        assertEquals(Validador.PRECIO_OBLIGATORIO, Validador.validarPrecio("-100"))
        assertEquals(Validador.PRECIO_OBLIGATORIO, Validador.validarPrecio("12345678901"))
    }

    // --- Filtros · rango de precios (HU-17) ---

    /** RF-19: mínimo menor que el máximo, iguales o con un campo vacío (sin límite) es válido. */
    @Test
    fun rangoPrecio_valido() {
        assertNull(Validador.validarRangoPrecio("100000", "500000"))
        assertNull(Validador.validarRangoPrecio("100000", "100000"))
        assertNull(Validador.validarRangoPrecio("", "100000"))
        assertNull(Validador.validarRangoPrecio("500000", ""))
        assertNull(Validador.validarRangoPrecio("", ""))
    }

    /** RF-19: mínimo 500.000 con máximo 100.000 muestra «El precio mínimo no puede ser mayor que el máximo». */
    @Test
    fun rangoPrecio_minimoMayorQueMaximo_esInvalido() {
        assertEquals(Validador.PRECIO_RANGO_INVALIDO, Validador.validarRangoPrecio("500000", "100000"))
        assertEquals(Validador.PRECIO_RANGO_INVALIDO, Validador.validarRangoPrecio("1", "0"))
    }

    // --- Mensajes exactos (sección 1.5) ---

    /** Los textos de los mensajes son exactamente los aprobados en la sección 1.5 de la guía. */
    @Test
    fun mensajes_igualesALaGuia() {
        assertEquals("El nombre es obligatorio", Validador.NOMBRE_OBLIGATORIO)
        assertEquals("Ingresa un correo válido", Validador.CORREO_INVALIDO)
        assertEquals("La contraseña debe tener al menos 6 caracteres", Validador.CONTRASENA_CORTA)
        assertEquals("Las contraseñas no coinciden", Validador.CONTRASENAS_NO_COINCIDEN)
        assertEquals("La contraseña es obligatoria", Validador.CONTRASENA_OBLIGATORIA)
        assertEquals("El título es obligatorio", Validador.TITULO_OBLIGATORIO)
        assertEquals("El título debe tener al menos 10 caracteres", Validador.TITULO_CORTO)
        assertEquals("La descripción es obligatoria", Validador.DESCRIPCION_OBLIGATORIA)
        assertEquals("La descripción debe tener al menos 20 caracteres", Validador.DESCRIPCION_CORTA)
        assertEquals("Indica un precio o escribe '0' si es gratis", Validador.PRECIO_OBLIGATORIO)
        assertEquals("El precio mínimo no puede ser mayor que el máximo", Validador.PRECIO_RANGO_INVALIDO)
    }
}
