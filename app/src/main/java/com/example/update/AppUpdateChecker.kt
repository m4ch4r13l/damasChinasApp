package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val apkUrl: String,
    val releaseNotes: String
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_MANIFEST_BYTES = 64 * 1024
    private const val MAX_NOTES_LENGTH = 500

    private val VERSION_PATTERN = Regex("""^v?(\d+(?:\.\d+){0,3})$""", RegexOption.IGNORE_CASE)

    private val ALLOWED_UPDATE_HOSTS = setOf(
        "raw.githubusercontent.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    fun isPlaceholderUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.isBlank() ||
            trimmed.contains("TU_USUARIO", ignoreCase = true) ||
            trimmed.contains("TU_REPO", ignoreCase = true)
    }

    fun isAllowedUpdateUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank() || trimmed.length > 2048 || trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return false
        }
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        val host = parsed.host?.lowercase() ?: return false
        val path = parsed.path?.lowercase().orEmpty()
        if (scheme != "https") return false
        if (!parsed.userInfo.isNullOrEmpty()) return false
        if (host !in ALLOWED_UPDATE_HOSTS) return false
        return path.isNotBlank() && path.startsWith("/")
    }

    fun isRemoteVersionNewer(currentVersion: String, remoteVersion: String): Boolean {
        val currentParts = parseVersionParts(currentVersion) ?: return false
        val remoteParts = parseVersionParts(remoteVersion) ?: return false
        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val cur = currentParts.getOrElse(i) { 0 }
            val rem = remoteParts.getOrElse(i) { 0 }
            if (rem != cur) return rem > cur
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int>? {
        val match = VERSION_PATTERN.matchEntire(version.trim()) ?: return null
        val numeric = match.groupValues[1]
        return numeric.split('.').map { segment ->
            segment.toIntOrNull() ?: return null
        }
    }

    fun parseUpdateManifest(
        rawJson: String,
        currentVersion: String
    ): UpdateCheckResult {
        val json = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return UpdateCheckResult.Error("El archivo de versión no tiene un formato JSON válido.")

        val remoteVersion = json.optString("version", "").trim().removePrefix("v").removePrefix("V")
        val apkUrl = json.optString("apkUrl", "").trim()
        val notes = json.optString("notas", "").trim().take(MAX_NOTES_LENGTH)

        if (parseVersionParts(remoteVersion) == null) {
            return UpdateCheckResult.Error("La versión remota no tiene un formato válido.")
        }
        if (isPlaceholderUrl(apkUrl)) {
            return UpdateCheckResult.NotConfigured
        }
        if (!isAllowedUpdateUrl(apkUrl)) {
            return UpdateCheckResult.Error("El enlace de actualización no pertenece a un origen HTTPS de GitHub válido.")
        }

        return if (isRemoteVersionNewer(currentVersion, remoteVersion)) {
            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    currentVersion = currentVersion.trim().removePrefix("v").removePrefix("V"),
                    latestVersion = remoteVersion,
                    apkUrl = apkUrl,
                    releaseNotes = notes.ifBlank { "Mejoras generales y correcciones de errores." }
                )
            )
        } else {
            UpdateCheckResult.UpToDate(currentVersion.trim())
        }
    }

    suspend fun checkForUpdate(
        manifestUrl: String = BuildConfig.UPDATE_MANIFEST_URL,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (isPlaceholderUrl(manifestUrl)) {
            return@withContext UpdateCheckResult.NotConfigured
        }
        if (!isAllowedUpdateUrl(manifestUrl)) {
            return@withContext UpdateCheckResult.Error("La URL de actualización configurada no es válida.")
        }

        var connection: HttpURLConnection? = null
        try {
            val baseUrl = manifestUrl.trim()
            val separator = if ('?' in baseUrl) "&" else "?"
            val freshUrl = "$baseUrl${separator}t=${System.currentTimeMillis()}"
            val url = URL(freshUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
                setRequestProperty("Pragma", "no-cache")
            }

            val statusCode = connection.responseCode
            if (statusCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult.Error("No se pudo consultar actualizaciones (HTTP $statusCode).")
            }

            val body = connection.inputStream.use { input ->
                val buffer = ByteArray(4096)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_MANIFEST_BYTES) {
                        return@withContext UpdateCheckResult.Error("El archivo de versión excede el tamaño permitido.")
                    }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }

            parseUpdateManifest(body, currentVersion)
        } catch (_: Exception) {
            UpdateCheckResult.Error("No se pudo conectar con GitHub para buscar actualizaciones.")
        } finally {
            connection?.disconnect()
        }
    }

    fun openUpdateDownloadInBrowser(context: Context, apkUrl: String): Boolean {
        if (!isAllowedUpdateUrl(apkUrl) || isPlaceholderUrl(apkUrl)) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl.trim())).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
