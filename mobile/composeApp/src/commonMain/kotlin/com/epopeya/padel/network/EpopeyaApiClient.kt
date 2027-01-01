package com.epopeya.padel.network

import com.epopeya.padel.model.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class ApiException(val statusCode: Int, message: String) : Exception(message)

class EpopeyaApiClient {

    private val jsonFormat = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        explicitNulls = false
    }

    private val client = HttpClient {
        install(ContentNegotiation) {
            json(jsonFormat)
        }
        install(HttpTimeout) {
            connectTimeoutMillis = 3500
            requestTimeoutMillis = 8000
            socketTimeoutMillis = 8000
        }
    }

    private fun normalizeBaseUrl(baseUrl: String): String =
        baseUrl.trim().trimEnd('/')

    suspend fun consultarEstadoOnboarding(baseUrl: String): EstadoOnboardingResponse {
        val response = client.get("${normalizeBaseUrl(baseUrl)}/api/v1/onboarding/estado")
        return parseOrThrow(response)
    }

    suspend fun activarCapitanInicial(
        baseUrl: String,
        request: ActivarCapitanInicialRequest
    ): TeamSnapshotResponse {
        val response = client.post("${normalizeBaseUrl(baseUrl)}/api/v1/onboarding/activar-capitan") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        return parseOrThrow(response)
    }

    suspend fun accederConCodigo(baseUrl: String, codigo: String): TeamSnapshotResponse {
        val response = client.post("${normalizeBaseUrl(baseUrl)}/api/v1/onboarding/acceder") {
            contentType(ContentType.Application.Json)
            setBody(AccederConCodigoRequest(codigoAcceso = codigo.trim().uppercase()))
        }
        return parseOrThrow(response)
    }

    suspend fun fetchSnapshot(baseUrl: String, codigoAcceso: String): TeamSnapshotResponse {
        val response = client.get("${normalizeBaseUrl(baseUrl)}/api/v1/sync/snapshot") {
            header("X-Access-Code", codigoAcceso.trim().uppercase())
        }
        return parseOrThrow(response)
    }

    suspend fun pushMutations(
        baseUrl: String,
        codigoAcceso: String,
        mutations: List<SyncMutationDto>
    ): SyncPushResponse {
        val response = client.post("${normalizeBaseUrl(baseUrl)}/api/v1/sync/push") {
            header("X-Access-Code", codigoAcceso.trim().uppercase())
            contentType(ContentType.Application.Json)
            setBody(SyncPushRequest(mutations = mutations))
        }
        return parseOrThrow(response)
    }

    private suspend inline fun <reified T> parseOrThrow(response: HttpResponse): T {
        if (response.status.isSuccess()) {
            return response.body()
        }
        val errText = try {
            val bodyStr = response.bodyAsText()
            jsonFormat.decodeFromString<ApiErrorResponse>(bodyStr).mensaje ?: bodyStr
        } catch (_: Exception) {
            "Error HTTP ${response.status.value}"
        }
        throw ApiException(response.status.value, errText.ifBlank { "Error del servidor (${response.status.value})" })
    }
}
