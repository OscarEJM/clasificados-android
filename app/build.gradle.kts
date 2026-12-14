import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Llaves públicas de Supabase: viven en local.properties, que no se sube a GitHub (RN-20).
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "com.univalle.clasificados"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.univalle.clasificados"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Usuario de prueba de HU-03 (lo crea Oscar en Firebase). Viene de local.properties, que no
        // se sube a GitHub, y solo lo recibe la prueba SesionPersistenteTest; no va dentro de la app.
        // Solo se envían si existen: Android rechaza argumentos vacíos al lanzar las pruebas.
        propiedadesLocales.getProperty("PRUEBA_CORREO")?.takeIf { it.isNotBlank() }?.let {
            testInstrumentationRunnerArguments["correoPrueba"] = it
        }
        propiedadesLocales.getProperty("PRUEBA_CONTRASENA")?.takeIf { it.isNotBlank() }?.let {
            testInstrumentationRunnerArguments["contrasenaPrueba"] = it
        }
        // Segunda cuenta de prueba (HU-09): para comprobar que Ajustes cambia al cambiar de cuenta.
        propiedadesLocales.getProperty("PRUEBA2_CORREO")?.takeIf { it.isNotBlank() }?.let {
            testInstrumentationRunnerArguments["correoPrueba2"] = it
        }
        propiedadesLocales.getProperty("PRUEBA2_CONTRASENA")?.takeIf { it.isNotBlank() }?.let {
            testInstrumentationRunnerArguments["contrasenaPrueba2"] = it
        }
        // Tercera cuenta de prueba (HU-18): una cuenta que nunca publica, para «Aún no has publicado anuncios».
        propiedadesLocales.getProperty("PRUEBA3_CORREO")?.takeIf { it.isNotBlank() }?.let {
            testInstrumentationRunnerArguments["correoPrueba3"] = it
        }
        propiedadesLocales.getProperty("PRUEBA3_CONTRASENA")?.takeIf { it.isNotBlank() }?.let {
            testInstrumentationRunnerArguments["contrasenaPrueba3"] = it
        }

        buildConfigField("String", "SUPABASE_URL", "\"${propiedadesLocales.getProperty("SUPABASE_URL", "")}\"")
        buildConfigField("String", "SUPABASE_KEY", "\"${propiedadesLocales.getProperty("SUPABASE_KEY", "")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// HU-26 · Evidencia de ejecución de las pruebas unitarias (RNF-18): al correr `.\gradlew test`
// la terminal muestra cada prueba con su resultado y al final el total, para demostrar en vivo
// que se ejecutan. Las pruebas se corren siempre, aunque nada haya cambiado desde la última vez
// (sin esto Gradle diría «listo» sin volver a probar). También muestra el enlace del reporte, que Gradle
// solo muestra cuando alguna prueba falla; en la terminal de Android Studio se abre con un clic. No cambia
// ninguna prueba ni la app.
tasks.withType<Test>().configureEach {
    outputs.upToDateWhen { false }
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    val carpetaReporte = reports.html.outputLocation
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun beforeTest(prueba: TestDescriptor) {}
        override fun afterTest(prueba: TestDescriptor, resultado: TestResult) {}
        override fun afterSuite(suite: TestDescriptor, resultado: TestResult) {
            if (suite.parent == null) {
                println(
                    "\nResultado: ${resultado.testCount} pruebas, ${resultado.successfulTestCount} pasaron, " +
                        "${resultado.failedTestCount} fallaron, ${resultado.skippedTestCount} omitidas"
                )
                println(
                    "Reporte: ${carpetaReporte.get().file("index.html").asFile.toPath().toUri()}"
                )
            }
        }
    })
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Firebase: Authentication y Firestore
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)

    // Supabase: Storage para las fotos
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.storage)
    implementation(libs.ktor.client.okhttp)

    // Coil: carga de las fotos de los anuncios desde Supabase (HU-07)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Espresso 3.7 funciona con Android 16+; la versión que trae Compose (3.5) falla en esos emuladores.
    androidTestImplementation(libs.androidx.test.espresso)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
