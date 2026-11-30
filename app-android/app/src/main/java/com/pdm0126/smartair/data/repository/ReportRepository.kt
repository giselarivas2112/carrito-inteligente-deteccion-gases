package com.pdm0126.smartair.data.repository

import com.pdm0126.smartair.data.api.ApiService
import com.pdm0126.smartair.data.local.SessionManager
import com.pdm0126.smartair.model.AddReadingsRequest
import com.pdm0126.smartair.model.CreateReportRequest
import com.pdm0126.smartair.model.PendingReport
import com.pdm0126.smartair.model.ReportDetailResponse
import com.pdm0126.smartair.model.ReportDto
import com.pdm0126.smartair.model.UpdateReportRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private class ApiException(message: String) : Exception(message)

class ReportRepository(
    private val api: ApiService,
    private val session: SessionManager
) {

    private suspend fun requireToken(): String =
        session.token.first()?.takeIf { it.isNotBlank() }
            ?: throw ApiException("Tu sesión expiró. Inicia sesión de nuevo.")

    private suspend fun <T> safe(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                Exception("No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.")
            )
        }
    }

    suspend fun save(pending: PendingReport): Result<String> = safe {
        val token = requireToken()

        if (pending.reportId == null) {
            val res = api.createReport(
                token,
                CreateReportRequest(
                    title = "Inspección automática",
                    startedAt = pending.startedAt,
                    routeSegments = pending.summary
                )
            )
            val id = res.report?.id
            if (!res.success || id == null) {
                throw ApiException(res.message.ifBlank { "No se pudo crear el reporte" })
            }
            pending.reportId = id
        }

        val reportId = pending.reportId!!

        if (!pending.readingsSaved) {
            val res = api.addReadings(token, reportId, AddReadingsRequest(pending.readings))
            if (!res.success) {
                throw ApiException(res.message.ifBlank { "No se pudieron guardar las lecturas" })
            }
            pending.readingsSaved = true
        }

        val res = api.updateReport(
            token,
            reportId,
            UpdateReportRequest(
                status = "completed",
                riskLevel = pending.riskLevel,
                finishedAt = pending.finishedAt,
                durationSeconds = pending.durationSeconds
            )
        )
        if (!res.success) {
            throw ApiException(res.message.ifBlank { "No se pudo cerrar el reporte" })
        }

        reportId
    }

    suspend fun getReports(): Result<List<ReportDto>> = safe {
        val res = api.getReports(requireToken())
        if (!res.success) throw ApiException(res.message.ifBlank { "No se pudieron cargar los reportes" })
        res.reports
    }

    suspend fun getReport(reportId: String): Result<ReportDetailResponse> = safe {
        val res = api.getReport(requireToken(), reportId)
        if (!res.success || res.report == null) {
            throw ApiException(res.message.ifBlank { "No se pudo cargar el reporte" })
        }
        res
    }
}
