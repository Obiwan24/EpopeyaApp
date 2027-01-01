package com.epopeya.padel.platform

import com.epopeya.padel.config.BackendConfig
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.*
import platform.Network.*
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import platform.darwin.dispatch_get_global_queue
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT

@OptIn(ExperimentalForeignApi::class)
actual class LocalPersistenceDriver actual constructor() {

    private fun bundleFilePath(): String {
        val fm = NSFileManager.defaultManager
        val urls = fm.URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask)
        val baseDirUrl = (urls.firstOrNull() as? NSURL)
            ?.URLByAppendingPathComponent("EpopeyaPadelOffline", isDirectory = true)
        val dirPath = baseDirUrl?.path ?: (NSTemporaryDirectory() + "EpopeyaPadelOffline")
        if (!fm.fileExistsAtPath(dirPath)) {
            fm.createDirectoryAtPath(dirPath, withIntermediateDirectories = true, attributes = null, error = null)
        }
        return "$dirPath/offline_bundle_v1.json"
    }

    actual fun loadBundleJson(): String? {
        val path = bundleFilePath()
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return null
        val nsStr = NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
        return nsStr?.toString()
    }

    actual fun saveBundleJson(json: String) {
        val path = bundleFilePath()
        @Suppress("CAST_NEVER_SUCCEEDS")
        val nsString = json as NSString
        nsString.writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    }

    actual fun clear() {
        val path = bundleFilePath()
        val fm = NSFileManager.defaultManager
        if (fm.fileExistsAtPath(path)) {
            fm.removeItemAtPath(path, error = null)
        }
    }
}

actual class NetworkMonitor actual constructor() {
    private val _isOnline = MutableStateFlow(true)
    actual val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val monitor = nw_path_monitor_create()

    init {
        nw_path_monitor_set_update_handler(monitor) { path ->
            val status = nw_path_get_status(path)
            _isOnline.value = (status == nw_path_status_satisfied)
        }
        nw_path_monitor_set_queue(
            monitor,
            dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)
        )
        nw_path_monitor_start(monitor)
    }
}

actual fun defaultBackendBaseUrl(): String =
    BackendConfig.resolveBaseUrl("http://localhost:8080")

actual fun copyTextToClipboard(text: String) {
    UIPasteboard.generalPasteboard.string = text
}

actual fun openExternalBrowser(url: String) {
    val nsUrl = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(
        nsUrl,
        options = emptyMap<Any?, Any>(),
        completionHandler = null
    )
}
