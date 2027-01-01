package com.epopeya.padel.platform

import kotlinx.coroutines.flow.StateFlow

expect class LocalPersistenceDriver() {
    fun loadBundleJson(): String?
    fun saveBundleJson(json: String)
    fun clear()
}

expect class NetworkMonitor() {
    val isOnline: StateFlow<Boolean>
}

expect fun defaultBackendBaseUrl(): String

expect fun copyTextToClipboard(text: String)

expect fun openExternalBrowser(url: String)
