package com.pdm0126.smartair.data.api

import com.pdm0126.smartair.model.AuthResponse
import com.pdm0126.smartair.model.LoginRequest
import com.pdm0126.smartair.model.RegisterRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

object ApiConfig {
    const val BASE_URL = "https://smartair-api-e2sj.onrender.com"
}

// Un solo cliente HTTP para toda la app (después lo usará también ReportRepository)
object ApiClient {
    val http: HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }
            )
        }
        // Render gratis "se duerme" y la primera petición puede tardar casi un minuto
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 60_000
            socketTimeoutMillis = 60_000
        }
        install(Logging) {
            level = LogLevel.INFO
        }
    }
}

class ApiService(private val client: HttpClient = ApiClient.http) {

    suspend fun register(request: RegisterRequest): AuthResponse {
        return client.post("${ApiConfig.BASE_URL}/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<AuthResponse>()
    }

    suspend fun login(request: LoginRequest): AuthResponse {
        return client.post("${ApiConfig.BASE_URL}/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<AuthResponse>()
    }
}