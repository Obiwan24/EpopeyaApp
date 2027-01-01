package com.epopeya.padel.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import com.epopeya.padel.config.BackendConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AndroidPlatformContext {
    lateinit var appContext: Context
}

private class EpopeyaSqliteHelper(context: Context) :
    SQLiteOpenHelper(context, "epopeya_offline_v1.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS offline_store (
                store_key TEXT PRIMARY KEY NOT NULL,
                payload_json TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }
}

actual class LocalPersistenceDriver actual constructor() {
    private val helper = EpopeyaSqliteHelper(AndroidPlatformContext.appContext.applicationContext)

    actual fun loadBundleJson(): String? {
        val db = helper.readableDatabase
        db.rawQuery(
            "SELECT payload_json FROM offline_store WHERE store_key = ?",
            arrayOf("main_bundle")
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    actual fun saveBundleJson(json: String) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                """
                INSERT OR REPLACE INTO offline_store (store_key, payload_json, updated_at)
                VALUES (?, ?, ?)
                """.trimIndent(),
                arrayOf<Any>("main_bundle", json, System.currentTimeMillis())
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    actual fun clear() {
        val db = helper.writableDatabase
        db.delete("offline_store", null, null)
    }
}

actual class NetworkMonitor actual constructor() {
    private val connectivityManager =
        AndroidPlatformContext.appContext.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    actual val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        _isOnline.value = true
                    }

                    override fun onLost(network: Network) {
                        _isOnline.value = checkCurrentConnectivity()
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities
                    ) {
                        _isOnline.value = networkCapabilities.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_INTERNET
                        )
                    }
                }
            )
        } catch (_: Exception) {
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        return try {
            val active = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }
}

actual fun defaultBackendBaseUrl(): String =
    BackendConfig.resolveBaseUrl("http://10.0.2.2:8080")

actual fun copyTextToClipboard(text: String) {
    val ctx = AndroidPlatformContext.appContext
    val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Código Epopeya", text))
}

actual fun openExternalBrowser(url: String) {
    val ctx = AndroidPlatformContext.appContext
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        ctx.startActivity(intent)
    } catch (_: Exception) {
    }
}
