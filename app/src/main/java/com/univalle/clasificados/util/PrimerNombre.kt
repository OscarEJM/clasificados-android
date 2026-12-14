package com.univalle.clasificados.util

/**
 * Primer nombre para el saludo «Hola, <primer nombre>» del encabezado de Inicio
 * (HU-24 · Nuevo encabezado y mosaico de categorías en Inicio, RF-10 y RF-33).
 * Función pura, sin Android, para probarla con JUnit.
 *
 * @param nombre nombre completo del perfil (colección `usuarios`); puede venir vacío o `null`.
 * @return la primera palabra del nombre, sin espacios («Laura Gómez» → «Laura», « Ana » → «Ana»),
 * o vacío si no hay nombre; con vacío el saludo dice solo «Hola».
 */
fun primerNombre(nombre: String?): String =
    nombre.orEmpty().trim().split(Regex("\\s+")).firstOrNull().orEmpty()
