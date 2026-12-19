package com.kernel.ide.data.remote

import com.kernel.ide.domain.core.PackageDomain
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Metadata fetched live from the PyPI JSON API for seamless online package discovery
 * and automatic requirement resolution.
 */
data class OnlinePackageInfo(
    val normalizedName: String,
    val version: String,
    val summary: String,
    val requiresNativeWheel: Boolean,
    val dependencies: List<String>,
    val isPureWheelAvailable: Boolean,
)

/**
 * Safe HTTPS-only client for read-only package metadata lookup against https://pypi.org/pypi/<pkg>/json.
 * Strictly validates PEP 503 package identifiers before issuing requests and degrades gracefully offline.
 */
class PyPiRegistryClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {

    private val depNameRegex = Regex("""^\s*([A-Za-z0-9][A-Za-z0-9._-]*)""")

    suspend fun fetchPackageInfo(rawName: String): Result<OnlinePackageInfo> =
        withContext(Dispatchers.IO) {
            val normalized = PackageDomain.normalizePackageName(rawName)
            if (!PackageDomain.isValidPackageName(normalized)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid package identifier: $rawName"),
                )
            }

            runCatching {
                val url = "https://pypi.org/pypi/$normalized/json"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "Kernel-IDE/1.0")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Package '$normalized' not found on registry (HTTP ${response.code})")
                    }
                    val body = response.body?.string() ?: error("Empty registry response")
                    parsePyPiJson(normalized, body)
                }
            }
        }

    private fun parsePyPiJson(requestedNormalized: String, jsonText: String): OnlinePackageInfo {
        val root = JSONObject(jsonText)
        val info = root.getJSONObject("info")
        val canonicalName = PackageDomain.normalizePackageName(info.optString("name", requestedNormalized))
        val version = info.optString("version", "0.0.0").ifBlank { "0.0.0" }
        val summary = info.optString("summary", "").trim()
        val requiresDist = info.optJSONArray("requires_dist") ?: JSONArray()

        val deps = LinkedHashSet<String>()
        for (i in 0 until requiresDist.length()) {
            val entry = requiresDist.optString(i)
            // Skip optional extra dependencies (e.g., "; extra == 'dev'")
            if (entry.contains("extra ==", ignoreCase = true) || entry.contains("extra==", ignoreCase = true)) {
                continue
            }
            val match = depNameRegex.find(entry) ?: continue
            val depNormalized = PackageDomain.normalizePackageName(match.groupValues[1])
            if (depNormalized.isNotEmpty() && depNormalized != canonicalName) {
                deps += depNormalized
            }
        }

        val urls = root.optJSONArray("urls") ?: JSONArray()
        var hasPureWheel = false
        var hasBinaryWheel = false
        for (i in 0 until urls.length()) {
            val item = urls.optJSONObject(i) ?: continue
            val filename = item.optString("filename", "").lowercase()
            if (filename.endsWith(".whl")) {
                if (filename.contains("none-any.whl")) {
                    hasPureWheel = true
                } else {
                    hasBinaryWheel = true
                }
            }
        }

        val nativeRequired = PackageDomain.requiresNativeWheel(canonicalName) ||
            (!hasPureWheel && hasBinaryWheel)

        return OnlinePackageInfo(
            normalizedName = canonicalName,
            version = version,
            summary = summary,
            requiresNativeWheel = nativeRequired,
            dependencies = deps.take(12).toList(),
            isPureWheelAvailable = hasPureWheel,
        )
    }
}
