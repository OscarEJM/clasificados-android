package com.univalle.clasificados.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.univalle.clasificados.model.Usuario
import com.univalle.clasificados.util.RedDisponible
import com.univalle.clasificados.util.SinConexion
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Resultado de intentar crear una cuenta (HU-04). */
enum class ResultadoRegistro {
    /** La cuenta se creó y el usuario quedó con la sesión iniciada (RN-04). */
    CREADA,

    /** El correo ya pertenece a otra cuenta (RF-05). */
    CORREO_EXISTENTE,

    /** No hay internet (RN-18). */
    SIN_CONEXION,

    /** Cualquier otro fallo de Firebase. */
    ERROR
}

/** Resultado de intentar iniciar sesión (HU-05). */
enum class ResultadoInicioSesion {
    /** Las credenciales son correctas: queda la sesión iniciada (RF-06). */
    ENTRO,

    /** Contraseña equivocada o correo inexistente; no se indica cuál de los dos (RF-07). */
    CREDENCIALES_INCORRECTAS,

    /** No hay internet (RN-18). */
    SIN_CONEXION,

    /** Cualquier otro fallo, por ejemplo demasiados intentos seguidos. */
    ERROR
}

/**
 * Acceso a Firebase Authentication y al perfil del usuario en Firestore. Es la única clase que
 * habla con Firebase sobre la sesión y las cuentas; las pantallas lo hacen a través de los
 * ViewModels. Firebase guarda la sesión por sí solo, así que la app no guarda nada en el
 * dispositivo (RNF-06) y nunca guarda contraseñas (RNF-17).
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /**
     * Emite `true` cuando hay un usuario con sesión y `false` cuando no lo hay (HU-03). Emite el
     * estado actual apenas alguien empieza a escuchar y vuelve a emitir cada vez que la sesión
     * cambia (por ejemplo al registrarse, iniciar o cerrar sesión).
     */
    val sesionActiva: Flow<Boolean> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    /**
     * Crea la cuenta con correo y contraseña (RF-03) y guarda nombre y teléfono en
     * `usuarios/{uid}`. Al crearse, Firebase deja la sesión iniciada y la navegación lleva a Inicio.
     * Se ejecuta sin poder cancelarse: al iniciarse la sesión la pantalla de Registro se cierra,
     * y el perfil se debe guardar igual.
     *
     * @param telefono teléfono opcional; vacío se guarda como `null`.
     */
    suspend fun registrar(
        nombre: String,
        correo: String,
        telefono: String,
        contrasena: String
    ): ResultadoRegistro = withContext(NonCancellable) {
        try {
            RedDisponible.exigir() // HU-21: sin internet no se intenta crear la cuenta.
            val resultado = auth.createUserWithEmailAndPassword(correo, contrasena).await()
            val uid = resultado.user?.uid ?: return@withContext ResultadoRegistro.ERROR
            val perfil = Usuario(nombre = nombre, telefono = telefono.ifBlank { null })
            db.collection(COLECCION_USUARIOS).document(uid).set(perfil).await()
            ResultadoRegistro.CREADA
        } catch (e: FirebaseAuthUserCollisionException) {
            ResultadoRegistro.CORREO_EXISTENTE
        } catch (e: SinConexion) {
            ResultadoRegistro.SIN_CONEXION
        } catch (e: FirebaseNetworkException) {
            ResultadoRegistro.SIN_CONEXION
        } catch (e: Exception) {
            ResultadoRegistro.ERROR
        }
    }

    /**
     * Inicia sesión con correo y contraseña (RF-06). Con credenciales válidas Firebase deja la
     * sesión iniciada y la navegación lleva a Inicio. Firebase responde el mismo error para
     * contraseña equivocada y para correo inexistente, así que ambos dan
     * [ResultadoInicioSesion.CREDENCIALES_INCORRECTAS] (RF-07).
     */
    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoInicioSesion =
        try {
            RedDisponible.exigir() // HU-21: sin internet no se intenta iniciar sesión.
            auth.signInWithEmailAndPassword(correo, contrasena).await()
            ResultadoInicioSesion.ENTRO
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            ResultadoInicioSesion.CREDENCIALES_INCORRECTAS
        } catch (e: FirebaseAuthInvalidUserException) {
            ResultadoInicioSesion.CREDENCIALES_INCORRECTAS
        } catch (e: SinConexion) {
            ResultadoInicioSesion.SIN_CONEXION
        } catch (e: FirebaseNetworkException) {
            ResultadoInicioSesion.SIN_CONEXION
        } catch (e: Exception) {
            ResultadoInicioSesion.ERROR
        }

    /**
     * Emite el uid del usuario con sesión, o `null` si no hay sesión (HU-09). Vuelve a emitir cada
     * vez que cambia la cuenta, así Ajustes muestra los datos de la nueva cuenta (criterio 2).
     */
    val uidActual: Flow<String?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    /**
     * Cierra la sesión en este teléfono (HU-10 · RF-08). No necesita internet: Firebase solo
     * borra la sesión guardada en el dispositivo. [sesionActiva] y [uidActual] avisan del cambio.
     */
    fun cerrarSesion() = auth.signOut()

    /** Uid de la cuenta con sesión en este momento, o `null` sin sesión. Es el autor del anuncio (RN-05, HU-14). */
    fun uid(): String? = auth.currentUser?.uid

    /** Correo de la cuenta con sesión, que vive en Firebase Authentication (sección 1.8). */
    fun correoActual(): String = auth.currentUser?.email.orEmpty()

    /**
     * Perfil guardado en `usuarios/{uid}` (nombre y teléfono) para la tarjeta de Ajustes (HU-09 ·
     * RF-33). Se pide al servidor: como la caché de Firestore está solo en memoria (RN-17), sin
     * internet debe dar error y no un perfil vacío.
     *
     * @return el perfil, o `null` si la cuenta no tiene perfil guardado.
     */
    suspend fun perfil(uid: String): Usuario? =
        RedDisponible.exigir().let { db.collection(COLECCION_USUARIOS) }.document(uid)
            .get(Source.SERVER)
            .await()
            .toObject(Usuario::class.java)

    companion object {
        /** Colección de perfiles de usuario en Firestore (sección 1.8). */
        const val COLECCION_USUARIOS = "usuarios"
    }
}
