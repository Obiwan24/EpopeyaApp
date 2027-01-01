package com.epopeya.padel.config

/**
 * Configuración centralizada del servidor Backend.
 *
 * ANTES DE COMPILAR PARA PRODUCCIÓN (Cloudflare Pages + APK Android):
 * Pega tu URL pública de Google Cloud Run en [PRODUCTION_BACKEND_URL], sin barra final.
 * Ejemplo:
 *   const val PRODUCTION_BACKEND_URL: String = "https://epopeya-backend-xxxxxx-ew.a.run.app"
 *
 * Mientras [PRODUCTION_BACKEND_URL] esté vacía (""), cada plataforma usa su URL local de desarrollo:
 * - Android Emulador -> http://10.0.2.2:8080
 * - Web / PWA (wasmJs) e iOS -> http://localhost:8080
 */
object BackendConfig {
    const val PRODUCTION_BACKEND_URL: String = ""

    val hasProductionUrl: Boolean
        get() = PRODUCTION_BACKEND_URL.trim().isNotEmpty()

    fun resolveBaseUrl(localDevFallback: String): String {
        val prod = PRODUCTION_BACKEND_URL.trim().trimEnd('/')
        return prod.ifEmpty { localDevFallback }
    }
}
