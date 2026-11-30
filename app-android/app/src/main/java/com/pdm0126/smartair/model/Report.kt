package com.pdm0126.smartair.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ReportSummary(
    val environment: String = "safe",
    val fire: Boolean = false,
    val recommendation: String = "",
    val safeCount: Int = 0,
    val cautionCount: Int = 0,
    val dangerCount: Int = 0,
    val samples: Int = 0
)

@Serializable
data class CreateReportRequest(
    val title: String,
    val startedAt: String,
    val routeSegments: ReportSummary
)

@Serializable
data class ReadingRequest(
    val sensorType: String,
    val value: Double,
    val unit: String,
    val riskLevel: String
)

@Serializable
data class AddReadingsRequest(val readings: List<ReadingRequest>)

@Serializable
data class UpdateReportRequest(
    val status: String,
    val riskLevel: String,
    val finishedAt: String,
    val durationSeconds: Int
)

@Serializable
data class ApiResult(
    val success: Boolean = false,
    val message: String = ""
)

@Serializable
data class ReportDto(
    val id: String,
    val title: String = "",
    val status: String = "",
    @SerialName("risk_level") val riskLevel: String = "safe",
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    @SerialName("route_segments") val routeSegments: JsonElement? = null
)

@Serializable
data class ReadingDto(
    @SerialName("sensor_type") val sensorType: String = "",
    val value: String = "0",
    val unit: String = "",
    @SerialName("risk_level") val riskLevel: String = "safe"
)

@Serializable
data class CreateReportResponse(
    val success: Boolean = false,
    val message: String = "",
    val report: ReportDto? = null
)

@Serializable
data class ReportsResponse(
    val success: Boolean = false,
    val message: String = "",
    val reports: List<ReportDto> = emptyList()
)

@Serializable
data class ReportDetailResponse(
    val success: Boolean = false,
    val message: String = "",
    val report: ReportDto? = null,
    val readings: List<ReadingDto> = emptyList()
)

class PendingReport(
    val startedAt: String,
    val finishedAt: String,
    val durationSeconds: Int,
    val riskLevel: String,
    val summary: ReportSummary,
    val readings: List<ReadingRequest>,
    var reportId: String? = null,
    var readingsSaved: Boolean = false
)
