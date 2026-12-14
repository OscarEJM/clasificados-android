# Resumen de las pruebas unitarias – Clasificados

> HU-26 · Evidencia de ejecución de las pruebas unitarias (RNF-18).
> Este archivo explica qué revisa cada prueba unitaria, cuántos casos tiene y cómo ejecutarlas en vivo en la tercera entrega.

| | |
|---|---|
| **Comando** | `.\gradlew test` (en la terminal de Android Studio) |
| **Total** | 13 archivos · **62 pruebas** · 0 fallidas |
| **Dónde están** | `app/src/test/java/com/univalle/clasificados/` (carpetas `model` y `util`) |
| **Reporte** | `app/build/reports/tests/testDebugUnitTest/index.html` |
| **Evidencias** | `evidencias/HU-26/` (capturas con fecha en el nombre) |

Las pruebas unitarias revisan la **lógica pura** de la app: validaciones de los formularios, formatos, búsqueda, filtros y orden. No necesitan emulador, internet, Firebase ni Supabase, por eso corren en segundos en el computador.

---

## 1. Qué revisa cada archivo

| # | Archivo | Qué revisa | Casos | Ejemplo válido | Ejemplo inválido | Historia |
|---|---|---|---|---|---|---|
| 1 | `ValidadorTest` | Todas las validaciones de los formularios (registro, inicio de sesión, publicar y filtros) y que los mensajes sean los exactos de la guía | 21 | Correo «ana@mail.com»; título de 10 caracteres «Bicicleta!»; precio «0» | Correo «anamail.com» → «Ingresa un correo válido»; precio «A convenir» → «Indica un precio o escribe '0' si es gratis»; mínimo 500.000 y máximo 100.000 → «El precio mínimo no puede ser mayor que el máximo» | HU-22 (RF-04, RF-07, RF-23, RF-19) |
| 2 | `ValidadorPublicarTest` | Pasos 1 y 2 de Publicar: categoría, título, descripción, precio y limpieza del precio | 5 | Categoría «empleos»; precio «1200000» | Sin categoría → «Por favor selecciona una categoría para continuar»; título «Apto» → «El título debe tener al menos 10 caracteres» | HU-12 (RF-22, RF-23) |
| 3 | `ValidadorFotosTest` | Paso 3 de Publicar: formato y tamaño de cada foto, y mínimo 1 foto | 3 | Foto JPG de 2 MB; PNG de 5 MB | GIF → no se acepta; JPG de 5 MB + 1 byte → no se acepta; 0 fotos → «Agrega al menos 1 foto» | HU-13 (RF-24) |
| 4 | `ValidadorContactoTest` | Paso 4 de Publicar: ciudad obligatoria, correo de contacto y las 10 ciudades en orden | 3 | Ciudad «Tuluá»; correo «ana.gomez@email.com» | Sin ciudad → «Selecciona tu ciudad para que te encuentren»; correo «ana@email» → «Por favor ingresa un email válido» | HU-14 (RF-25) |
| 5 | `FiltradoTest` | Filtros del listado: ciudad, rango de precio, fecha (24 h, 7 y 30 días), los 4 órdenes y la combinación de filtros | 5 | Filtrar «Tuluá» deja solo el anuncio de Tuluá | Un anuncio de hace 30 horas no sale con «Últimas 24 horas» | HU-17 (RF-18) |
| 6 | `BusquedaTest` | Búsqueda por título: sin distinguir mayúsculas, solo en el título y sin espacios sobrantes | 3 | «BICI» encuentra «Bicicleta de ruta talla M» y «Bicicleta eléctrica de segunda» | «acuarela», que solo está en la descripción, no encuentra nada | HU-15 (RF-16, RF-17) |
| 7 | `RecientesTest` | Sección «Anuncios recientes» de Inicio: del más nuevo al más antiguo y máximo 10 | 5 | 4 anuncios → se muestran los 4, ordenados | 15 anuncios → solo los 10 más recientes; lista vacía → nada | HU-25 (RF-35) |
| 8 | `PrimerNombreTest` | Saludo de Inicio «Hola, <primer nombre>» | 3 | «Laura Gómez» → «Laura» | Sin nombre → vacío (el saludo dice solo «Hola») | HU-24 (RF-33) |
| 9 | `FormatoPrecioTest` | Precio en pesos colombianos con punto de miles | 2 | 1200000 → «$1.200.000» | 0 → «$0» (gratis, no «Gratis» ni vacío) | HU-07 (RN-21, RNF-13) |
| 10 | `TiempoTranscurridoTest` | Texto «Hace …» del detalle, en español y con singular y plural | 4 | Hace 2 h → «Hace 2 horas»; 1 día → «Hace 1 día» | Fecha en el futuro → «Hace un momento» (no un número negativo) | HU-08 (RF-14) |
| 11 | `InicialesTest` | Iniciales del avatar en Ajustes | 3 | «Ana Gómez» → «AG» | Sin nombre → la primera letra del correo, «P» | HU-09 (RF-33) |
| 12 | `EnlacesFotosTest` | Ruta y número de una foto dentro del bucket, para editar y borrar fotos | 2 | Enlace de la foto 3 → ruta `uid123/anuncio9/3.jpg` y número 3 | Enlace de otro sitio → sin ruta | HU-19 (RF-29) |
| 13 | `CategoriaTest` | Las 13 categorías en el orden de la guía, las 5 de Inicio y la búsqueda por id | 3 | Id «empleos» → Empleos | Id «no-existe» → ninguna | HU-06 (RF-10, RF-11) |
| | **Total** | | **62** | | | |

**Cómo leer una prueba:** cada prueba llama a una función de la app con un dato y compara el resultado con el esperado. Por ejemplo, en `ValidadorTest`:

```kotlin
@Test
fun correo_sinFormato_esInvalido() {
    assertEquals(Validador.CORREO_INVALIDO, Validador.validarCorreo("anamail.com"))
}
```

Si la función devolviera otra cosa, la prueba fallaría y Gradle la marcaría en rojo.

---

## 2. Paso a paso para la presentación en vivo

### Antes de la llamada (5 minutos)

1. Abre **Android Studio** con el proyecto `clasificados-android`.
2. En GitHub Desktop, revisa que estás en la rama `main` (o `desarrollo`) actualizada.
3. Ensaya una vez el paso 3 de abajo. La primera ejecución del día tarda más (unos 30 a 60 segundos) porque Gradle arranca; las siguientes tardan unos 10 segundos.
4. Deja abierto en una pestaña del editor el archivo `ValidadorTest.kt` (`app/src/test/java/com/univalle/clasificados/util/`), para mostrar el código.

### Durante la llamada

1. **Comparte la pantalla de Android Studio.**
2. **Muestra el código de las pruebas.** En la pestaña del proyecto abre `app/src/test/java/com/univalle/clasificados/util/` y entra a `ValidadorTest.kt`. Explica una prueba, por ejemplo `correo_sinFormato_esInvalido` (ver el ejemplo de arriba). Si quieres, muestra también `RecientesTest.kt`, la más nueva.
3. **Abre la terminal.** Abajo a la izquierda toca el ícono **Terminal**, o usa el menú **View → Tool Windows → Terminal** (atajo **Alt + F12**). Debe aparecer una línea que termina en `clasificados-android>`.
4. **Escribe el comando y presiona Enter:**

   ```powershell
   .\gradlew test
   ```

5. **Qué debe aparecer:**
   - Una lista con cada prueba y la palabra **PASSED**, por ejemplo `ValidadorTest > correo_sinFormato_esInvalido PASSED`.
   - Al final: **`Resultado: 62 pruebas, 62 pasaron, 0 fallaron, 0 omitidas`** y debajo **`Reporte: file:///…/app/build/reports/tests/testDebugUnitTest/index.html`**.
   - Y después: **`BUILD SUCCESSFUL`**.

   Puedes subir con la rueda del mouse para que el profesor vea las pruebas de cada archivo.
6. **Abre el reporte en el navegador.** Haz clic en el enlace de la línea **`Reporte:`** de la terminal (si no se abre con un clic, prueba con Ctrl + clic). Si prefieres, en la misma terminal escribe y presiona Enter:

   ```powershell
   start app\build\reports\tests\testDebugUnitTest\index.html
   ```

   Se abre en el navegador. Muestra:
   - Arriba: **62 tests, 0 failures, 100% successful**.
   - La tabla con cada clase y su número de pruebas.
   - Haz clic en una clase (por ejemplo `ValidadorTest`) para ver la lista de sus 21 pruebas, todas en verde.
   - Abajo, la fecha y hora en que se generó («Generated by Gradle … at …»): es la de ese momento.
7. **Cierra mostrando este archivo** (`evidencias/RESUMEN_PRUEBAS.md`) si el profesor pregunta qué revisa cada prueba.

### Si algo sale distinto

| Qué pasa | Qué hacer |
|---|---|
| Dice que `gradlew` no se reconoce | Escribe `.\gradlew test` con el punto y la barra al principio, y revisa que la terminal esté en la carpeta `clasificados-android`. |
| Tarda mucho la primera vez | Es normal: Gradle está arrancando. Espera sin cerrar la terminal. |
| Al final aparecen «Deprecated Gradle features were used…» o «Problems report is available…» | Son avisos de los complementos de Android para versiones futuras de Gradle, no errores. Lo que cuenta es «Resultado: 62 pruebas, 62 pasaron, 0 fallaron» y «BUILD SUCCESSFUL». |
| Alguna prueba sale **FAILED** | Gradle muestra cuál y por qué (qué esperaba y qué recibió). No debería pasar: el 13/12/2026 pasaron las 62. |
| El reporte no abre con el enlace ni con `start` | En la pestaña del proyecto cambia la vista de «Android» a «Project», abre `app/build/reports/tests/testDebugUnitTest/`, clic derecho sobre `index.html` → **Open In → Browser**. |

**Otra forma de mostrarlas (opcional):** en `ValidadorTest.kt`, el triángulo verde junto al nombre de la clase corre solo esas 21 pruebas y muestra el resultado en el panel **Run** de Android Studio, con una marca verde por prueba.

---

## 3. Evidencias guardadas

| Archivo | Qué muestra |
|---|---|
| `HU-26/2026-12-13-01-terminal-resultado.png` | La terminal de Android Studio después de `.\gradlew test`: «Resultado: 62 pruebas, 62 pasaron, 0 fallaron, 0 omitidas», el enlace del reporte, «BUILD SUCCESSFUL» y la fecha del reloj de Windows |
| `HU-26/2026-12-13-01b-terminal-pruebas.png` | La misma ejecución más arriba: cada prueba con PASSED (por ejemplo las de `ValidadorTest`) |
| `HU-26/2026-12-13-02-reporte-resumen.png` | El reporte: 62 pruebas, 0 fallidas, 100 %, el detalle por clase y la fecha de generación |
| `HU-26/2026-12-13-03-reporte-recientestest.png` | El detalle de `RecientesTest` (HU-25): sus 5 pruebas en verde |
| `HU-26/2026-12-13-04-diagrama-como-se-ejecutan-las-pruebas.png` | Diagrama de flujo: qué pasa desde que se escribe `.\gradlew test` hasta el resultado (para explicar las pruebas sin mostrar código) |
| `HU-26/2026-12-13-05-diagrama-ejemplo-prueba-del-correo.png` | Diagrama de flujo del ejemplo del correo de `ValidadorTest`: caso válido «ana@mail.com» y caso inválido «anamail.com» |
| `HU-26/2026-12-13-06-diagrama-ejemplo-anuncios-recientes.png` | Diagrama de flujo del ejemplo de `RecientesTest` (HU-25): 15 anuncios desordenados quedan en los 10 más recientes y en orden |
| `HU-22/` | Las capturas de la historia HU-22 (54 pruebas en ese momento) |

Para que el reporte y la terminal funcionen así, `app/build.gradle.kts` tiene una configuración de HU-26: las pruebas se ejecutan siempre, aunque nada haya cambiado, y la terminal muestra cada una con su resultado y el total. No cambia ninguna prueba ni la app.
