package com.univalle.clasificados

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.FotoParaSubir
import com.univalle.clasificados.data.repository.FotosRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.model.Ciudad
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

/**
 * Rutina de una sola vez que carga los 20 anuncios de demostración del cierre del Sprint 4
 * (aprobados por Oscar el 01/12/2026), para que la app se vea ordenada en la revisión, la
 * segunda entrega y el video. No es una prueba de ninguna historia.
 *
 * Solo se ejecuta si se pide de forma explícita con el argumento `cargarDatosDemo=si`:
 * ```
 * ./gradlew connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.univalle.clasificados.CargarDatosDemo" "-Pandroid.testInstrumentationRunnerArguments.cargarDatosDemo=si"
 * ```
 * Al correr todas las pruebas sin ese argumento, se salta.
 *
 * Publica como la app: inicia sesión con prueba@ (12 anuncios) y con prueba2@ (8), sube las fotos
 * a la carpeta `{uid}/{id}/` de Supabase y guarda el anuncio en Firestore a nombre de esa cuenta,
 * así se cumplen las reglas de seguridad de HU-16. prueba3@ no publica nada (estado 13b).
 *
 * Los anuncios tienen ids fijos `demo-01` a `demo-20`: si se vuelve a correr, borra cada uno con
 * sus fotos y lo crea de nuevo, en vez de duplicarlos. Las fechas son relativas al momento de la
 * carga (de hace 1 hora a hace 40 días), para que se noten el orden y los filtros de fecha.
 *
 * Las fotos están en `app/src/androidTest/assets/datos-demo/` (`NN-k.jpg`: anuncio NN, foto k) y
 * vienen de Pexels (pexels.com), con licencia gratuita que permite usarlas sin atribución.
 */
@RunWith(AndroidJUnit4::class)
class CargarDatosDemo {

    /**
     * Un anuncio de demostración.
     * @property numero número del anuncio (01 a 20): da el id `demo-NN` y el nombre de sus fotos.
     * @property cuenta 1 = prueba@, 2 = prueba2@.
     * @property horasAtras hace cuántas horas se publicó.
     * @property fotos cuántas fotos tiene en los assets.
     */
    private data class Demo(
        val numero: Int,
        val categoria: Categoria,
        val titulo: String,
        val descripcion: String,
        val precio: Long,
        val ciudad: Ciudad,
        val cuenta: Int,
        val horasAtras: Long,
        val fotos: Int,
        val telefono: String? = null
    ) {
        val id get() = "demo-%02d".format(numero)
    }

    private val dia = 24L

    private val anuncios = listOf(
        Demo(1, Categoria.EMPLEOS, "Auxiliar administrativo con experiencia en Excel",
            "Empresa de distribución busca auxiliar administrativo para facturación, archivo y manejo de hojas de cálculo. Contrato a término fijo, horario de lunes a viernes. Se requiere experiencia mínima de un año.",
            1_600_000, Ciudad.TULUA, 1, 1, 2, "(+57) 310 555 0101"),
        Demo(2, Categoria.EMPLEOS, "Mesero o mesera para restaurante fines de semana",
            "Restaurante en el norte de la ciudad busca personal de servicio para sábados y domingos de 11 a. m. a 9 p. m. Pago por día más propinas. No se requiere experiencia, solo buena actitud.",
            90_000, Ciudad.CALI, 2, 3 * dia, 2),
        Demo(3, Categoria.VIVIENDA, "Apartamento de 3 habitaciones cerca al centro",
            "Arriendo apartamento en tercer piso con 3 habitaciones, 2 baños, sala comedor, cocina integral y balcón. A cinco cuadras del parque principal. Incluye parqueadero para moto.",
            1_200_000, Ciudad.TULUA, 1, 5, 3, "(+57) 315 555 0303"),
        Demo(4, Categoria.VIVIENDA, "Casa campestre con piscina en venta",
            "Vendo casa campestre en lote de 2.000 m² con piscina, kiosco, zona de BBQ y árboles frutales. Cuatro habitaciones y vía pavimentada hasta la entrada. Escrituras al día.",
            480_000_000, Ciudad.PEREIRA, 2, 12 * dia, 2, "(+57) 320 555 0404"),
        Demo(5, Categoria.VIVIENDA, "Habitación amoblada para estudiante",
            "Habitación con cama, escritorio, closet y baño privado en casa familiar tranquila. Incluye servicios e internet. Cerca de universidades y de la estación del metro.",
            550_000, Ciudad.MEDELLIN, 1, 25 * dia, 1),
        Demo(6, Categoria.SERVICIOS, "Plomería y arreglos eléctricos a domicilio",
            "Reparo fugas, cambio llaves y sanitarios, instalo tomas y lámparas, y reviso cortos eléctricos. Atiendo el mismo día, con garantía en el trabajo. El precio es por visita de diagnóstico.",
            50_000, Ciudad.TULUA, 1, 1 * dia, 2, "(+57) 311 555 0606"),
        Demo(7, Categoria.SERVICIOS, "Mudanzas y acarreos dentro de la ciudad",
            "Furgón cerrado con dos ayudantes para trasteos de apartamentos y oficinas. Embalamos muebles y electrodomésticos con cuidado. Precio base por trasteo pequeño dentro de la ciudad.",
            180_000, Ciudad.BOGOTA, 2, 9 * dia, 3, "(+57) 301 555 0707"),
        Demo(8, Categoria.COMUNIDAD, "Grupo de caminatas ecológicas los domingos",
            "Te invitamos a nuestras caminatas por senderos de la región todos los domingos a las 6 a. m. Es gratis y abierto a todas las edades. Trae agua, gorra y ropa cómoda.",
            0, Ciudad.TULUA, 1, 2 * dia, 2),
        Demo(9, Categoria.COMUNIDAD, "Donación de ropa y juguetes en buen estado",
            "Tenemos cajas con ropa de niños y adultos, y juguetes en buen estado para donar a familias que los necesiten. Se pueden recoger entre semana en horario de oficina.",
            0, Ciudad.CALI, 2, 35 * dia, 2),
        Demo(10, Categoria.VEHICULOS, "Carro hatchback rojo 2018, único dueño",
            "Vendo carro hatchback modelo 2018 con 62.000 km, aire acondicionado, mantenimientos en concesionario y SOAT vigente. Muy económico en combustible. Precio negociable.",
            28_500_000, Ciudad.CALI, 1, 4 * dia, 1, "(+57) 316 555 1010"),
        Demo(11, Categoria.VEHICULOS, "Moto Yamaha FZ 2021 con papeles al día",
            "Moto Yamaha FZ modelo 2021 con 18.000 km, llantas nuevas, SOAT y técnico-mecánica al día. Siempre guardada en parqueadero. Se entrega con dos cascos.",
            9_800_000, Ciudad.BARRANQUILLA, 2, 18 * dia, 2),
        Demo(12, Categoria.TECNOLOGIA, "Portátil Lenovo ThinkPad, Core i5 y 16 GB de RAM",
            "Portátil Lenovo ThinkPad con procesador Core i5, 16 GB de RAM y disco SSD de 512 GB. Batería en buen estado, ideal para trabajo y estudio. Se entrega con cargador original.",
            2_300_000, Ciudad.BOGOTA, 1, 6, 2),
        Demo(13, Categoria.TECNOLOGIA, "Celular Samsung Galaxy A54 como nuevo",
            "Samsung Galaxy A54 de 256 GB, sin rayones, con caja, cargador y forro. Batería al 95 %. Libre para cualquier operador. Se puede revisar antes de comprar.",
            950_000, Ciudad.BUCARAMANGA, 2, 7 * dia, 2, "(+57) 318 555 1313"),
        Demo(14, Categoria.ELECTRONICA, "Televisor LG de 55 pulgadas 4K",
            "Televisor LG Smart TV de 55 pulgadas con resolución 4K, control remoto y soporte de pared. Funciona perfecto; lo vendo porque compré uno más grande.",
            1_700_000, Ciudad.MANIZALES, 1, 15 * dia, 2),
        Demo(15, Categoria.MASCOTAS, "Cachorros criollos en adopción responsable",
            "Tres cachorros de dos meses, desparasitados y con primera vacuna, buscan un hogar responsable. Son juguetones y sociables. La adopción es gratuita con compromiso de esterilización.",
            0, Ciudad.TULUA, 1, 8, 3, "(+57) 312 555 1515"),
        Demo(16, Categoria.EDUCACION, "Clases de inglés personalizadas en línea",
            "Profesora con certificado internacional ofrece clases de inglés por videollamada para niños y adultos. Conversación, gramática y preparación de exámenes. Precio por hora de clase.",
            40_000, Ciudad.CARTAGENA, 2, 20 * dia, 1),
        Demo(17, Categoria.SALUD, "Bicicleta estática para rehabilitación",
            "Bicicleta estática con resistencia ajustable y pantalla de tiempo, distancia y calorías. Ideal para rehabilitación de rodilla o ejercicio en casa. Poco uso.",
            650_000, Ciudad.PASTO, 1, 28 * dia, 2),
        Demo(18, Categoria.EVENTOS, "Alquiler de sonido y luces para fiestas",
            "Alquilamos equipo de sonido profesional, luces LED y DJ para cumpleaños, grados y matrimonios. Incluye transporte, montaje y desmontaje. Precio por evento de 5 horas.",
            350_000, Ciudad.TULUA, 1, 3 * dia, 2, "(+57) 314 555 1818"),
        Demo(19, Categoria.MODA, "Chaqueta de cuero para hombre talla M",
            "Chaqueta de cuero negra para hombre, talla M, con forro interior y cierre metálico. Usada pocas veces, en excelente estado. Se puede probar antes de comprar.",
            220_000, Ciudad.MEDELLIN, 2, 40 * dia, 1),
        Demo(20, Categoria.DEPORTES, "Balón de fútbol profesional y guayos talla 41",
            "Vendo balón de fútbol profesional número 5 y guayos talla 41 para césped natural, usados una temporada. Buen estado. Se venden juntos.",
            160_000, Ciudad.CALI, 1, 10 * dia, 2)
    )

    /** Carga los 20 anuncios con las dos cuentas y revisa que todos queden en Firestore. */
    @Test
    fun cargar() = runBlocking {
        val argumentos = InstrumentationRegistry.getArguments()
        assumeTrue("Solo se carga con cargarDatosDemo=si", argumentos.getString("cargarDatosDemo") == "si")
        for (cuenta in 1..2) {
            val sufijo = if (cuenta == 1) "" else "2"
            val correo = argumentos.getString("correoPrueba$sufijo").orEmpty()
            val contrasena = argumentos.getString("contrasenaPrueba$sufijo").orEmpty()
            assumeTrue("Falta la cuenta prueba$sufijo en local.properties", correo.isNotBlank() && contrasena.isNotBlank())
            val auth = FirebaseAuth.getInstance()
            auth.signOut()
            val uid = auth.signInWithEmailAndPassword(correo, contrasena).await().user!!.uid
            anuncios.filter { it.cuenta == cuenta }.forEach { publicar(it, uid, correo) }
        }
        // Se revisa con la sesión de prueba2@ todavía abierta: las reglas solo dejan leer con sesión.
        val guardados = anuncios.count { demo ->
            FirebaseFirestore.getInstance().collection(AnunciosRepository.COLECCION_ANUNCIOS)
                .document(demo.id).get(Source.SERVER).await().exists()
        }
        FirebaseAuth.getInstance().signOut()
        assertEquals(anuncios.size, guardados)
    }

    /** Borra el anuncio si ya existía (con sus fotos), sube las fotos y guarda el anuncio. */
    private suspend fun publicar(demo: Demo, uid: String, correo: String) {
        val fotos = FotosRepository()
        val documento = FirebaseFirestore.getInstance()
            .collection(AnunciosRepository.COLECCION_ANUNCIOS).document(demo.id)
        // Las reglas no dejan cambiar la fecha al editar ni borrar un documento que no existe.
        if (documento.get(Source.SERVER).await().exists()) documento.delete().await()
        val anteriores = fotos.rutasDeCarpeta(uid, demo.id)
        if (anteriores.isNotEmpty()) fotos.borrarConReintentos(anteriores)

        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val archivos = (1..demo.fotos).map { k ->
            val bytes = assets.open("datos-demo/%02d-%d.jpg".format(demo.numero, k)).use { it.readBytes() }
            FotoParaSubir(bytes, "image/jpeg")
        }
        val enlaces = fotos.subirFotosAnuncio(uid, demo.id, archivos)
        val anuncio = Anuncio(
            id = demo.id,
            autorId = uid,
            categoria = demo.categoria.id,
            titulo = demo.titulo,
            tituloMinusculas = demo.titulo.lowercase(),
            descripcion = demo.descripcion,
            precio = demo.precio,
            fotos = enlaces,
            ciudad = demo.ciudad.nombre,
            correo = correo,
            telefono = demo.telefono,
            fechaPublicacion = Timestamp(Date(System.currentTimeMillis() - demo.horasAtras * 60 * 60 * 1000L))
        )
        documento.set(anuncio).await()
    }
}
