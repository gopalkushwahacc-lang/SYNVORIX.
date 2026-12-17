package com.aistudio.synvorix.kxmpzq.data

import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class FetchedYouTubeMetadata(
    val videoId: String,
    val canonicalUrl: String,
    val title: String,
    val channelTitle: String,
    val description: String,
    val tags: List<String>,
    val durationIso: String,
    val thumbnailUrl: String?,
    val thumbnailJpeg: ByteArray?,
    val usedOfficialDataApi: Boolean
)

data class YouTubeUploadOutcome(
    val videoId: String,
    val videoUrl: String,
    val thumbnailUploaded: Boolean,
    val note: String
)

data class YouTubeKeywordSignals(
    val autocompleteQueries: List<String>,
    val trendingTitles: List<String>,
    val sourceSummary: String
)

class YouTubeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val MP4_MEDIA = "video/mp4".toMediaType()
        private val JPEG_MEDIA = "image/jpeg".toMediaType()
        private val VIDEO_ID_REGEX = Regex(
            "(?:youtube\\.com/(?:watch\\?.*v=|shorts/|embed/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})"
        )
        private val RAW_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    }

    fun extractVideoId(rawUrlOrId: String): String? {
        val clean = rawUrlOrId.trim()
        if (clean.isBlank()) return null
        if (RAW_ID_REGEX.matches(clean)) return clean
        return VIDEO_ID_REGEX.find(clean)?.groupValues?.getOrNull(1)
    }

    suspend fun fetchVideoMetadata(
        rawUrlOrId: String,
        youtubeDataApiKey: String?
    ): Result<FetchedYouTubeMetadata> = withContext(Dispatchers.IO) {
        try {
            val videoId = extractVideoId(rawUrlOrId)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Valid YouTube link daalein (e.g. https://youtu.be/... ya https://youtube.com/watch?v=...)")
                )
            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            val apiKey = youtubeDataApiKey?.trim().orEmpty()

            var title = ""
            var channel = ""
            var description = ""
            var tags = emptyList<String>()
            var durationIso = ""
            var thumbUrl: String? = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
            var usedDataApi = false

            if (apiKey.isNotBlank()) {
                val url = "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails&id=$videoId&key=$apiKey"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val apiMsg = runCatching {
                            JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
                        }.getOrDefault("")
                        if (resp.code == 400 || resp.code == 403) {
                            throw IllegalStateException(
                                "YouTube API Key error (${resp.code}): ${apiMsg.ifBlank { "Check YouTube Data API v3 key in Vault." }}"
                            )
                        }
                    } else {
                        val items = JSONObject(bodyStr).optJSONArray("items")
                        if (items != null && items.length() > 0) {
                            val item = items.getJSONObject(0)
                            val snippet = item.optJSONObject("snippet")
                            val details = item.optJSONObject("contentDetails")
                            if (snippet != null) {
                                title = snippet.optString("title", "")
                                channel = snippet.optString("channelTitle", "")
                                description = snippet.optString("description", "")
                                val tagArr = snippet.optJSONArray("tags")
                                if (tagArr != null) {
                                    tags = (0 until tagArr.length()).mapNotNull {
                                        tagArr.optString(it).takeIf { t -> t.isNotBlank() }
                                    }.take(15)
                                }
                                val thumbs = snippet.optJSONObject("thumbnails")
                                thumbUrl = thumbs?.optJSONObject("maxres")?.optString("url")
                                    ?: thumbs?.optJSONObject("high")?.optString("url")
                                    ?: thumbs?.optJSONObject("medium")?.optString("url")
                                    ?: thumbUrl
                                usedDataApi = true
                            }
                            durationIso = details?.optString("duration", "").orEmpty()
                        }
                    }
                }
            }

            // Public oEmbed fallback when no YouTube Data API Key is saved
            if (title.isBlank()) {
                val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
                val oembedReq = Request.Builder()
                    .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                    .get()
                    .build()
                runCatching {
                    httpClient.newCall(oembedReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val json = JSONObject(resp.body?.string().orEmpty())
                            title = json.optString("title", title)
                            channel = json.optString("author_name", channel)
                            val oembedThumb = json.optString("thumbnail_url", "")
                            if (oembedThumb.isNotBlank()) thumbUrl = oembedThumb
                        }
                    }
                }
            }

            // Download actual YouTube thumbnail JPEG so Gemini Vision can inspect its design
            val thumbBytes = thumbUrl?.let { url ->
                runCatching {
                    httpClient.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.bytes()?.takeIf { it.isNotEmpty() } else null
                    }
                }.getOrNull()
            }

            Result.success(
                FetchedYouTubeMetadata(
                    videoId = videoId,
                    canonicalUrl = canonicalUrl,
                    title = title.ifBlank { "YouTube Video ($videoId)" },
                    channelTitle = channel.ifBlank { "Creator Channel" },
                    description = description.take(1200),
                    tags = tags,
                    durationIso = durationIso,
                    thumbnailUrl = thumbUrl,
                    thumbnailJpeg = thumbBytes,
                    usedOfficialDataApi = usedDataApi
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchYouTubeKeywordSignals(
        query: String,
        youtubeDataApiKey: String?
    ): YouTubeKeywordSignals = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().ifBlank { "hindi dj remix song" }
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        val suggestions = mutableListOf<String>()
        val trendingTitles = mutableListOf<String>()
        val sourceNotes = mutableListOf<String>()

        // 1. Live YouTube Search Autocomplete (No API key needed)
        runCatching {
            val url = "https://suggestqueries.google.com/complete/search?client=youtube&ds=yt&q=$encoded"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val jsonStart = raw.indexOf('[')
                    if (jsonStart >= 0) {
                        val rootArr = JSONArray(raw.substring(jsonStart))
                        val sugArr = rootArr.optJSONArray(1)
                        if (sugArr != null) {
                            for (i in 0 until sugArr.length()) {
                                val entry = sugArr.optJSONArray(i)?.optString(0).orEmpty().trim()
                                    .ifBlank { sugArr.optString(i).trim() }
                                if (entry.isNotBlank()) suggestions.add(entry)
                            }
                        }
                    }
                }
            }
            if (suggestions.isNotEmpty()) sourceNotes.add("YouTube Autocomplete (${suggestions.size})")
        }

        // 2. Official YouTube Data API v3 Search if user added a Data API Key
        val apiKey = youtubeDataApiKey?.trim().orEmpty()
        if (apiKey.isNotBlank()) {
            runCatching {
                val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&order=viewCount&maxResults=8&q=$encoded&key=$apiKey"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items")
                        if (items != null) {
                            for (i in 0 until items.length()) {
                                val title = items.optJSONObject(i)?.optJSONObject("snippet")?.optString("title").orEmpty().trim()
                                if (title.isNotBlank()) trendingTitles.add(title)
                            }
                        }
                    }
                }
                if (trendingTitles.isNotEmpty()) sourceNotes.add("YouTube API v3 Top Videos (${trendingTitles.size})")
            }
        }

        YouTubeKeywordSignals(
            autocompleteQueries = suggestions.distinct().take(10),
            trendingTitles = trendingTitles.distinct().take(8),
            sourceSummary = if (sourceNotes.isEmpty()) "Gemini AI Search Trends" else sourceNotes.joinToString(" + ")
        )
    }

    suspend fun uploadVideoResumable(
        oauthAccessToken: String,
        videoFile: File,
        title: String,
        description: String,
        tags: List<String>,
        privacy: YouTubePrivacy,
        thumbnailFile: File?,
        publishAtIsoUtc: String? = null
    ): Result<YouTubeUploadOutcome> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = oauthAccessToken.trim().removePrefix("Bearer ").trim()
            if (cleanToken.length < 15) {
                return@withContext Result.failure(
                    IllegalStateException("Valid YouTube OAuth 2.0 Access Token required for video upload.")
                )
            }
            if (!videoFile.exists() || videoFile.length() <= 0L) {
                return@withContext Result.failure(
                    IllegalStateException("Video MP4 file missing on device. Render the MP4 first.")
                )
            }

            val cleanSchedule = publishAtIsoUtc?.trim().orEmpty()
            val useSchedule = cleanSchedule.isNotBlank()

            val metadataJson = JSONObject().apply {
                put(
                    "snippet",
                    JSONObject().apply {
                        put("title", title.trim().take(98).ifBlank { "APEX Original Music" })
                        put(
                            "description",
                            buildString {
                                append(description.trim())
                                if (description.isNotBlank()) append("\n\n")
                                append("100% Original Royalty-Free AI Music generated with APEX.")
                            }.take(4900)
                        )
                        if (tags.isNotEmpty()) {
                            put("tags", JSONArray(tags.map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.take(20)))
                        }
                        put("categoryId", "10") // Music category
                    }
                )
                put(
                    "status",
                    JSONObject().apply {
                        if (useSchedule) {
                            // YouTube Data API requires privacyStatus="private" when publishAt is specified
                            put("privacyStatus", "private")
                            put("publishAt", cleanSchedule)
                        } else {
                            put("privacyStatus", privacy.apiValue)
                        }
                        put("selfDeclaredMadeForKids", false)
                    }
                )
            }

            val initReq = Request.Builder()
                .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                .addHeader("Authorization", "Bearer $cleanToken")
                .addHeader("X-Upload-Content-Length", videoFile.length().toString())
                .addHeader("X-Upload-Content-Type", "video/mp4")
                .post(metadataJson.toString().toRequestBody(JSON_MEDIA))
                .build()

            val uploadUrl = httpClient.newCall(initReq).execute().use { resp ->
                val errBody = if (!resp.isSuccessful) resp.body?.string().orEmpty() else ""
                if (!resp.isSuccessful) {
                    val msg = extractGoogleError(errBody, resp.code)
                    throw IllegalStateException(
                        if (resp.code == 401 || resp.code == 403) {
                            "YouTube OAuth Token expired or lacks youtube.upload scope (HTTP ${resp.code}): $msg"
                        } else {
                            "YouTube upload init failed (HTTP ${resp.code}): $msg"
                        }
                    )
                }
                resp.header("Location")
                    ?: throw IllegalStateException("YouTube API did not return resumable upload Location header.")
            }

            val putReq = Request.Builder()
                .url(uploadUrl)
                .addHeader("Authorization", "Bearer $cleanToken")
                .put(videoFile.asRequestBody(MP4_MEDIA))
                .build()

            val uploadedVideoId = httpClient.newCall(putReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractGoogleError(bodyStr, resp.code)
                    throw IllegalStateException("YouTube MP4 upload failed (HTTP ${resp.code}): $msg")
                }
                JSONObject(bodyStr).optString("id").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("YouTube upload finished but returned no video ID.")
            }

            var thumbUploaded = false
            var thumbNote = ""
            if (thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 0L) {
                val thumbReq = Request.Builder()
                    .url("https://www.googleapis.com/upload/youtube/v3/thumbnails/set?videoId=$uploadedVideoId")
                    .addHeader("Authorization", "Bearer $cleanToken")
                    .post(thumbnailFile.asRequestBody(JPEG_MEDIA))
                    .build()
                runCatching {
                    httpClient.newCall(thumbReq).execute().use { tResp ->
                        if (tResp.isSuccessful) {
                            thumbUploaded = true
                        } else {
                            thumbNote = " (Note: Custom thumbnail skipped HTTP ${tResp.code} — channel verification may be needed)"
                        }
                    }
                }
            }

            val watchUrl = "https://youtu.be/$uploadedVideoId"
            val statusMsg = if (useSchedule) {
                "Scheduled on YouTube to auto-publish at $cleanSchedule$thumbNote"
            } else {
                "Uploaded as ${privacy.label}$thumbNote"
            }
            Result.success(
                YouTubeUploadOutcome(
                    videoId = uploadedVideoId,
                    videoUrl = watchUrl,
                    thumbnailUploaded = thumbUploaded,
                    note = statusMsg
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractGoogleError(bodyStr: String, code: Int): String = runCatching {
        JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
    }.getOrDefault("").ifBlank { "HTTP $code" }
}
