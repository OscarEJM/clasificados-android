package com.univalle.clasificados.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.util.LIMITE_RECIENTES
import com.univalle.clasificados.util.RedDisponible
import kotlinx.coroutines.tasks.await

/** Acceso a los anuncios en Cloud Firestore (RNF-05). Las pantallas llegan aquí a través de su ViewModel. */
class AnunciosRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /**
     * La colección «anuncios», después de revisar que hay internet (HU-21 · RF-34): sin conexión
     * lanza [com.univalle.clasificados.util.SinConexion] y la operación no se intenta (RN-18).
     */
    private fun anunciosEnLaNube() = RedDisponible.exigir().let { db.collection(COLECCION_ANUNCIOS) }

    /**
     * Anuncios de una categoría, del más reciente al más antiguo (HU-07 · RF-12, RN-13).
     *
     * Se piden siempre al servidor ([Source.SERVER]): como la caché de Firestore está solo en
     * memoria (RN-17), pedirlos a la caché sin internet daría una lista vacía en vez de un error.
     * Sin conexión, la función lanza una excepción y el ViewModel muestra el mensaje de RN-18.
     *
     * Firestore necesita un índice compuesto (categoria + fechaPublicacion descendente) para
     * esta consulta; se crea una sola vez desde la consola de Firebase.
     *
     * @param categoriaId id de la categoría, por ejemplo «empleos».
     */
    suspend fun anunciosDeCategoria(categoriaId: String): List<Anuncio> =
        anunciosEnLaNube()
            .whereEqualTo(CAMPO_CATEGORIA, categoriaId)
            .orderBy(CAMPO_FECHA, Query.Direction.DESCENDING)
            .get(Source.SERVER)
            .await()
            .toObjects(Anuncio::class.java)

    /**
     * Todos los anuncios de todas las categorías, del más reciente al más antiguo, para la
     * búsqueda desde Inicio (HU-15 · RF-16). Firestore no busca «contiene», así que el ViewModel
     * los filtra por título. Se piden al servidor por la misma razón que [anunciosDeCategoria].
     * Ordenar por un solo campo no necesita índice compuesto.
     */
    suspend fun todosLosAnuncios(): List<Anuncio> =
        anunciosEnLaNube()
            .orderBy(CAMPO_FECHA, Query.Direction.DESCENDING)
            .get(Source.SERVER)
            .await()
            .toObjects(Anuncio::class.java)

    /**
     * Los [limite] anuncios más recientes de todas las categorías para la sección «Anuncios recientes»
     * de Inicio (HU-25 · Ver anuncios recientes en Inicio, RF-35, RN-13). Firestore ordena por fecha
     * y corta en [limite], así no se descargan todos. Ordenar por un solo campo no necesita índice
     * compuesto. Se pide al servidor por la misma razón que [anunciosDeCategoria]: sin internet debe
     * dar error y no una lista vacía (RF-34).
     */
    suspend fun anunciosRecientes(limite: Int = LIMITE_RECIENTES): List<Anuncio> =
        anunciosEnLaNube()
            .orderBy(CAMPO_FECHA, Query.Direction.DESCENDING)
            .limit(limite.toLong())
            .get(Source.SERVER)
            .await()
            .toObjects(Anuncio::class.java)

    /**
     * Los anuncios publicados por un usuario, del más reciente al más antiguo (HU-18 · Ver mis
     * anuncios; RF-28, RN-13). Firestore solo filtra por autor y el orden se hace aquí: pedirle
     * también el orden exigiría otro índice compuesto en la consola (decidido con Oscar). Se pide
     * al servidor por la misma razón que [anunciosDeCategoria].
     *
     * @param autorId uid del usuario con sesión.
     */
    suspend fun anunciosDeAutor(autorId: String): List<Anuncio> =
        anunciosEnLaNube()
            .whereEqualTo(CAMPO_AUTOR, autorId)
            .get(Source.SERVER)
            .await()
            .toObjects(Anuncio::class.java)
            .sortedByDescending { it.fechaPublicacion?.toDate()?.time ?: Long.MAX_VALUE }

    /**
     * Un anuncio por su id, para la pantalla 07 · Detalle (HU-08 · RF-14). Se pide al servidor
     * por la misma razón que [anunciosDeCategoria]: sin internet debe dar error.
     *
     * @param id id del documento en la colección «anuncios».
     * @return el anuncio, o `null` si ya no existe (por ejemplo, lo borró su autor).
     */
    suspend fun anuncio(id: String): Anuncio? =
        anunciosEnLaNube().document(id)
            .get(Source.SERVER)
            .await()
            .toObject(Anuncio::class.java)

    /**
     * Id nuevo para un anuncio, sin escribir nada todavía (HU-14). Se pide antes de subir las
     * fotos porque su carpeta en Supabase lleva el id del anuncio (sección 1.8).
     */
    fun nuevoId(): String = db.collection(COLECCION_ANUNCIOS).document().id

    /**
     * Guarda un anuncio nuevo con el id [id] (HU-14 · RF-26). La fecha de publicación la pone el
     * servidor de Firestore (RN-12), gracias a `@ServerTimestamp` en [Anuncio.fechaPublicacion].
     *
     * Se usa una transacción y no una escritura normal: sin internet, una escritura normal queda
     * en espera y se enviaría más tarde (dejando un anuncio cuyas fotos ya se borraron); la
     * transacción, en cambio, falla de una vez y el ViewModel muestra el mensaje de RN-18.
     */
    suspend fun crear(id: String, anuncio: Anuncio) {
        val referencia = anunciosEnLaNube().document(id)
        db.runTransaction { transaccion -> transaccion.set(referencia, anuncio) }.await()
    }

    /**
     * Borra un anuncio (HU-20 · Eliminar un anuncio; RF-30). Las reglas de HU-16 solo dejan hacerlo
     * al autor (RNF-16). Con una transacción, sin internet falla de una vez y no queda un borrado
     * pendiente que se haga más tarde.
     */
    suspend fun borrar(id: String) {
        val referencia = anunciosEnLaNube().document(id)
        db.runTransaction { transaccion -> transaccion.delete(referencia) }.await()
    }

    /**
     * Guarda los cambios de un anuncio (HU-19 · Editar un anuncio; RF-29). Solo cambia los datos
     * que se editan: el autor (RN-05) y la fecha de publicación (RN-12) no se tocan, y las reglas
     * de HU-16 solo dejan hacerlo al autor (RNF-16). Se usa una transacción por la misma razón que
     * en [crear]: sin internet falla de una vez y no queda una escritura pendiente.
     */
    suspend fun actualizar(id: String, anuncio: Anuncio) {
        val referencia = anunciosEnLaNube().document(id)
        val cambios = mapOf(
            CAMPO_CATEGORIA to anuncio.categoria,
            "titulo" to anuncio.titulo,
            "tituloMinusculas" to anuncio.tituloMinusculas,
            "descripcion" to anuncio.descripcion,
            "precio" to anuncio.precio,
            "fotos" to anuncio.fotos,
            "ciudad" to anuncio.ciudad,
            "correo" to anuncio.correo,
            "telefono" to anuncio.telefono
        )
        db.runTransaction { transaccion -> transaccion.update(referencia, cambios) }.await()
    }

    // --- Funciones de prueba de conexión (HU-02). Escriben y leen en la colección «pruebas». ---

    /** Escribe un documento de prueba y devuelve su id. */
    suspend fun escribirPrueba(): String {
        val referencia = db.collection(COLECCION_PRUEBAS)
            .add(
                mapOf(
                    "mensaje" to MENSAJE_PRUEBA,
                    "fecha" to FieldValue.serverTimestamp()
                )
            )
            .await()
        return referencia.id
    }

    /** Lee el mensaje del documento de prueba con el id dado. */
    suspend fun leerPrueba(id: String): String? =
        db.collection(COLECCION_PRUEBAS).document(id).get().await().getString("mensaje")

    companion object {
        const val COLECCION_ANUNCIOS = "anuncios"
        /** Campo con el id de la categoría del anuncio (sección 1.8). */
        const val CAMPO_CATEGORIA = "categoria"
        /** Campo con el uid del autor del anuncio (sección 1.8, RN-05). */
        const val CAMPO_AUTOR = "autorId"
        /** Campo con la fecha de publicación puesta por el servidor (RN-12). */
        const val CAMPO_FECHA = "fechaPublicacion"
        private const val COLECCION_PRUEBAS = "pruebas"
        const val MENSAJE_PRUEBA = "Prueba de conexión desde la app Clasificados"
    }
}
