package com.univalle.clasificados.data.repository

import com.univalle.clasificados.data.SupabaseCliente
import com.univalle.clasificados.util.EnlacesFotos
import com.univalle.clasificados.util.RedDisponible
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Una foto lista para subir (HU-14).
 * @property bytes contenido del archivo, tal como está en el teléfono.
 * @property tipo tipo del archivo: «image/jpeg» o «image/png».
 */
class FotoParaSubir(val bytes: ByteArray, val tipo: String)

/** Acceso a las fotos de los anuncios en Supabase Storage (bucket «anuncios-fotos», RNF-05). */
class FotosRepository(
    private val storage: Storage = SupabaseCliente.cliente.storage
) {

    /** El bucket de fotos, después de revisar que hay internet (HU-21 · RF-34, RN-18). */
    private val bucket get() = RedDisponible.exigir().let { storage.from(BUCKET) }

    /**
     * Ruta de la foto número [numero] (desde 1) de un anuncio: `{autorId}/{idAnuncio}/{n}.jpg`
     * (sección 1.8). Las PNG conservan su formato real aunque la ruta diga «.jpg»: Supabase
     * guarda el tipo del archivo y el navegador o Coil la muestran bien (aprobado por Oscar).
     */
    fun ruta(autorId: String, anuncioId: String, numero: Int) = "$autorId/$anuncioId/$numero.jpg"

    /**
     * Sube las fotos de un anuncio en orden y devuelve sus URL públicas (HU-14 · RF-26). Las
     * reglas de Supabase solo dejan subir dentro de la carpeta del propio usuario (RNF-15).
     *
     * Si una foto falla, borra las que ya alcanzaron a subir y lanza el error, para no dejar
     * fotos sueltas de un anuncio que no se creó.
     *
     * @param primerNumero número de la primera foto. Al editar (HU-19) las fotos nuevas siguen
     * después de la más alta que ya tiene el anuncio, para no pisar ninguna.
     */
    suspend fun subirFotosAnuncio(
        autorId: String,
        anuncioId: String,
        fotos: List<FotoParaSubir>,
        primerNumero: Int = 1
    ): List<String> {
        val subidas = mutableListOf<String>()
        try {
            fotos.forEachIndexed { indice, foto ->
                val ruta = ruta(autorId, anuncioId, primerNumero + indice)
                bucket.upload(ruta, foto.bytes) {
                    upsert = false
                    contentType = ContentType.parse(foto.tipo)
                }
                subidas += ruta
            }
        } catch (e: Exception) {
            borrar(subidas)
            throw e
        }
        return subidas.map { bucket.publicUrl(it) }
    }

    /**
     * Borra las fotos de un anuncio que no se pudo guardar (HU-14) y, más adelante, las de un
     * anuncio eliminado (HU-20 · RN-16). Si el borrado falla (por ejemplo sin internet), no se
     * interrumpe el resto: lo importante es avisar al usuario del primer error.
     */
    suspend fun borrarFotosAnuncio(autorId: String, anuncioId: String, cantidad: Int) =
        borrar((1..cantidad).map { ruta(autorId, anuncioId, it) })

    /**
     * Borra fotos por su enlace guardado en el anuncio (HU-19 · Editar: las que el usuario quitó).
     * Si algún borrado falla, no se interrumpe: la foto queda sin usar en el bucket.
     */
    suspend fun borrarPorEnlace(enlaces: List<String>) = borrar(enlaces.mapNotNull(EnlacesFotos::ruta))

    private suspend fun borrar(rutas: List<String>) {
        if (rutas.isEmpty()) return
        runCatching { bucket.delete(rutas) }
    }

    // --- Eliminar un anuncio (HU-20 · Eliminar un anuncio; RF-30, RN-16) ---

    /**
     * Todas las fotos guardadas en la carpeta `{autorId}/{anuncioId}` del bucket, incluidas las
     * que hubieran quedado de ediciones anteriores. Sirve también para comprobar, antes de borrar
     * nada, que Supabase responde: si no hay conexión, lanza el error y no se borra el anuncio.
     */
    suspend fun rutasDeCarpeta(autorId: String, anuncioId: String): List<String> {
        val carpeta = "$autorId/$anuncioId"
        return bucket.list(carpeta).map { "$carpeta/${it.name}" }
    }

    /**
     * Borra esas fotos; si falla, lo intenta de nuevo hasta [intentos] veces con una pausa corta
     * (aprobado por Oscar: las fotos de un anuncio eliminado también se deben borrar).
     * @return `true` si quedaron borradas.
     */
    suspend fun borrarConReintentos(rutas: List<String>, intentos: Int = 3): Boolean {
        if (rutas.isEmpty()) return true
        repeat(intentos) { intento ->
            try {
                bucket.delete(rutas)
                return true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (intento < intentos - 1) delay(PAUSA_REINTENTO_MS)
            }
        }
        return false
    }

    // --- Funciones de prueba de conexión (HU-02). Escriben y leen en la carpeta «pruebas/». ---

    /** Sube una imagen PNG de prueba y devuelve su URL pública. */
    suspend fun subirPrueba(imagenPng: ByteArray): String {
        bucket.upload(RUTA_PRUEBA, imagenPng) {
            upsert = true
            contentType = ContentType.Image.PNG
        }
        return bucket.publicUrl(RUTA_PRUEBA)
    }

    /** Descarga la imagen de prueba desde su URL pública. */
    suspend fun leerPrueba(): ByteArray = bucket.downloadPublic(RUTA_PRUEBA)

    companion object {
        const val BUCKET = "anuncios-fotos"
        /** Pausa entre intentos al borrar las fotos de un anuncio eliminado. */
        private const val PAUSA_REINTENTO_MS = 1_000L
        private const val RUTA_PRUEBA = "pruebas/prueba.png"
    }
}
