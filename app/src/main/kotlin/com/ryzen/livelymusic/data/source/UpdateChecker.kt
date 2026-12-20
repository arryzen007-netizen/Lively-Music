/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.data.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class UpdateAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

data class UpdateInfo(
    val version: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkAsset: UpdateAsset? = null,
    val pcZipAsset: UpdateAsset? = null,
)

data class UpdateCheckState(
    val isChecking: Boolean = false,
    val hasChecked: Boolean = false,
    val updateAvailable: Boolean = false,
    val latest: UpdateInfo? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedPath: String? = null,
    val message: String? = null,
    val error: String? = null,
    val showPromptDialog: Boolean = false,
)

class UpdateChecker(
    private val httpClient: OkHttpClient,
    private val latestReleaseApiUrl: String = DEFAULT_LATEST_API_URL,
) {
    companion object {
        const val DEFAULT_LATEST_API_URL =
            "https://api.github.com/repos/arryzen007-netizen/Lively-Music/releases/latest"

        fun isNewerVersion(remote: String, current: String): Boolean {
            val r = parseVersionParts(remote)
            val c = parseVersionParts(current)
            val maxLen = maxOf(r.size, c.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0 }
                val cv = c.getOrElse(i) { 0 }
                if (rv != cv) return rv > cv
            }
            return false
        }

        private fun parseVersionParts(raw: String): List<Int> =
            raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .split('.')
                .mapNotNull { it.toIntOrNull() }
    }

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchLatestRelease(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(latestReleaseApiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "LivelyMusic-Updater")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Update server returned HTTP ${resp.code}")
                }
                val body = resp.body?.string() ?: error("Empty update response")
                val obj = json.parseToJsonElement(body).jsonObject
                val tag = obj["tag_name"]?.jsonPrimitive?.content.orEmpty().trim()
                val version = tag.removePrefix("v").removePrefix("V")
                val title = obj["name"]?.jsonPrimitive?.content.orEmpty().ifBlank { tag }
                val notes = obj["body"]?.jsonPrimitive?.content.orEmpty().trim()
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.content.orEmpty()

                val assets = obj["assets"]?.jsonArray.orEmpty().mapNotNull { el ->
                    val a = el.jsonObject
                    val name = a["name"]?.jsonPrimitive?.content.orEmpty()
                    val url = a["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                    val size = a["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    if (name.isBlank() || url.isBlank()) null else UpdateAsset(name, url, size)
                }

                UpdateInfo(
                    version = version,
                    tagName = tag,
                    title = title,
                    releaseNotes = notes,
                    htmlUrl = htmlUrl,
                    apkAsset = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) },
                    pcZipAsset = assets.firstOrNull { it.name.endsWith(".zip", ignoreCase = true) },
                )
            }
        }
    }

    suspend fun downloadAsset(
        asset: UpdateAsset,
        destination: File,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            destination.parentFile?.mkdirs()
            val tmpFile = File(destination.parentFile, "${destination.name}.part")
            val req = Request.Builder()
                .url(asset.downloadUrl)
                .header("User-Agent", "LivelyMusic-Updater")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("Empty download body")
                val total = body.contentLength().takeIf { it > 0L } ?: asset.sizeBytes
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastPct = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            if (total > 0L) {
                                val pct = ((copied * 100L) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct / 100f)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (destination.exists()) destination.delete()
            if (!tmpFile.renameTo(destination)) {
                tmpFile.copyTo(destination, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f)
            destination
        }
    }
}
