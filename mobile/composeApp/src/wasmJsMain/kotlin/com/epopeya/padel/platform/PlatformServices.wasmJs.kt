package com.epopeya.padel.platform

import com.epopeya.padel.config.BackendConfig
import kotlinx.browser.window
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val BUNDLE_STORAGE_KEY = "epopeya_bundle_json_v1"

actual class LocalPersistenceDriver actual constructor() {
    actual fun loadBundleJson(): String? {
        return try {
            window.localStorage.getItem(BUNDLE_STORAGE_KEY)
        } catch (_: Throwable) {
            null
        }
    }

    actual fun saveBundleJson(json: String) {
        try {
            window.localStorage.setItem(BUNDLE_STORAGE_KEY, json)
        } catch (_: Throwable) {
            // Ignora errores si Safari está en navegación privada estricta o sin cuota
        }
    }

    actual fun clear() {
        try {
            window.localStorage.removeItem(BUNDLE_STORAGE_KEY)
        } catch (_: Throwable) {
        }
    }
}

actual class NetworkMonitor actual constructor() {
    private val _isOnline = MutableStateFlow(
        try {
            window.navigator.onLine
        } catch (_: Throwable) {
            true
        }
    )
    actual val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        window.addEventListener("online", { _isOnline.value = true })
        window.addEventListener("offline", { _isOnline.value = false })
    }
}

actual fun defaultBackendBaseUrl(): String =
    BackendConfig.resolveBaseUrl("http://localhost:8080")

actual fun copyTextToClipboard(text: String) {
    try {
        window.navigator.clipboard.writeText(text)
    } catch (_: Throwable) {
        // Sin acción si el contexto del navegador restringe el portapapeles sin HTTPS
    }
}

actual fun openExternalBrowser(url: String) {
    try {
        window.open(url, "_blank")
    } catch (_: Throwable) {
    }
}
