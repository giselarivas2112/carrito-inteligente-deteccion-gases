package com.pdm0126.smartair.data.api

import com.pdm0126.smartair.model.AddReadingsRequest
import com.pdm0126.smartair.model.ApiResult
import com.pdm0126.smartair.model.AuthResponse
import com.pdm0126.smartair.model.CreateReportRequest
import com.pdm0126.smartair.model.CreateReportResponse
import com.pdm0126.smartair.model.LoginRequest
import com.pdm0126.smartair.model.RegisterRequest
import com.pdm0126.smartair.model.ReportDetailResponse
import com.pdm0126.smartair.model.ReportsResponse
import com.pdm0126.smartair.model.UpdateReportRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

object ApiConfig {
    const val BASE_URL = "https://smartair-api-e2sj.onrender.com"
}

object ApiClient {
    val http: HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    encodeDefaults = true
                }
            )
        }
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

    private fun HttpRequestBuilder.auth(token: String) {
        header(HttpHeaders.Authorization, "Bearer $token")
    }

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

    suspend fun createReport(token: String, request: CreateReportRequest): CreateReportResponse {
        return client.post("${ApiConfig.BASE_URL}/api/reports") {
            auth(token)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<CreateReportResponse>()
    }

    suspend fun addReadings(token: String, reportId: String, request: AddReadingsRequest): ApiResult {
        return client.post("${ApiConfig.BASE_URL}/api/reports/$reportId/readings") {
            auth(token)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<ApiResult>()
    }

    suspend fun updateReport(token: String, reportId: String, request: UpdateReportRequest): ApiResult {
        return client.patch("${ApiConfig.BASE_URL}/api/reports/$reportId") {
            auth(token)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<ApiResult>()
    }

    suspend fun getReports(token: String): ReportsResponse {
        return client.get("${ApiConfig.BASE_URL}/api/reports") {
            auth(token)
        }.body<ReportsResponse>()
    }

    suspend fun getReport(token: String, reportId: String): ReportDetailResponse {
        return client.get("${ApiConfig.BASE_URL}/api/reports/$reportId") {
            auth(token)
        }.body<ReportDetailResponse>()
    }
}
