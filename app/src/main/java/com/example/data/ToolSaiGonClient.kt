package com.example.data

import com.example.model.TableRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.TimeUnit

sealed interface FetchTablesOutcome {
    data class Success(val tables: List<TableRecord>) : FetchTablesOutcome
    data class NeedLogin(val statusCode: Int?, val isHtmlRedirect: Boolean = false) : FetchTablesOutcome
    data class HttpError(val statusCode: Int) : FetchTablesOutcome
    data class MissingList(val message: String?) : FetchTablesOutcome
    data object InvalidJson : FetchTablesOutcome
    data object Timeout : FetchTablesOutcome
    data class NetworkError(val detail: String?) : FetchTablesOutcome
}

object ApiUrlValidator {
    const val DEFAULT_API_URL = "https://toolsaigon.com/api/tables"
    const val DEFAULT_SITE_URL = "https://toolsaigon.com"

    fun isValidHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeOrigin(rawUrl: String): String {
        return try {
            val uri = URI(rawUrl.trim())
            if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                val port = if (uri.port != -1 && uri.port != 443) ":${uri.port}" else ""
                "https://${uri.host}$port"
            } else {
                DEFAULT_SITE_URL
            }
        } catch (_: Exception) {
            DEFAULT_SITE_URL
        }
    }
}

class ToolSaiGonClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun fetchTables(
        apiUrl: String,
        cookieHeader: String,
        bearerToken: String
    ): FetchTablesOutcome = withContext(Dispatchers.IO) {
        val safeUrl = if (ApiUrlValidator.isValidHttpsUrl(apiUrl)) {
            apiUrl.trim()
        } else {
            return@withContext FetchTablesOutcome.NetworkError("URL HTTPS không hợp lệ")
        }

        val cleanToken = bearerToken.trim().removeSurrounding("\"")
        val cleanCookie = cookieHeader.trim()

        // Attempt 1: send cookies (and token if user explicitly saved one)
        val first = executeGet(safeUrl, cleanCookie, cleanToken)
        // If 401/403 and we didn't have token attached yet, no second attempt needed unless token exists
        first
    }

    private fun executeGet(url: String, cookie: String, token: String): FetchTablesOutcome {
        return try {
            val builder = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
            if (cookie.isNotEmpty()) {
                builder.header("Cookie", cookie)
            }
            if (token.isNotEmpty()) {
                builder.header("Authorization", "Bearer $token")
            }

            httpClient.newCall(builder.build()).execute().use { response ->
                val code = response.code
                val bodyText = response.body?.string().orEmpty()

                if (code == 401 || code == 403) {
                    return FetchTablesOutcome.NeedLogin(statusCode = code)
                }
                if (code !in 200..299) {
                    return FetchTablesOutcome.HttpError(statusCode = code)
                }
                if (bodyText.isBlank() || bodyText.trimStart().startsWith("<")) {
                    return FetchTablesOutcome.NeedLogin(statusCode = null, isHtmlRedirect = true)
                }

                when (val parsed = TablesParser.parse(bodyText)) {
                    is ParseOutcome.Success -> FetchTablesOutcome.Success(parsed.tables)
                    is ParseOutcome.MissingList -> FetchTablesOutcome.MissingList(parsed.message)
                    ParseOutcome.InvalidJson -> FetchTablesOutcome.InvalidJson
                }
            }
        } catch (_: SocketTimeoutException) {
            FetchTablesOutcome.Timeout
        } catch (_: InterruptedIOException) {
            FetchTablesOutcome.Timeout
        } catch (e: Exception) {
            FetchTablesOutcome.NetworkError(e.message)
        }
    }
}
