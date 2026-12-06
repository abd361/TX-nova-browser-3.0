package com.example.browser

import com.example.data.model.SearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object UrlUtils {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    private val domainPattern = Regex(
        pattern = "^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d{1,5})?(/.*)?$",
    )
    private val ipv4Pattern = Regex(
        pattern = "^(\\d{1,3}\\.){3}\\d{1,3}(:\\d{1,5})?(/.*)?$",
    )
    private val localhostPattern = Regex(
        pattern = "^localhost(:\\d{1,5})?(/.*)?$",
        option = RegexOption.IGNORE_CASE,
    )

    fun isLikelyUrl(rawInput: String): Boolean {
        val input = rawInput.trim()
        if (input.isEmpty() || input.contains(" ")) return false
        if (input.startsWith("http://", ignoreCase = true) ||
            input.startsWith("https://", ignoreCase = true) ||
            input.equals("about:blank", ignoreCase = true)
        ) {
            return true
        }
        return domainPattern.matches(input) ||
            ipv4Pattern.matches(input) ||
            localhostPattern.matches(input)
    }

    fun resolveInputToUrl(rawInput: String, searchEngine: SearchEngine): String {
        val input = rawInput.trim()
        if (input.isEmpty()) return ""
        if (input.startsWith("http://", ignoreCase = true) ||
            input.startsWith("https://", ignoreCase = true) ||
            input.equals("about:blank", ignoreCase = true)
        ) {
            return input
        }
        if (isLikelyUrl(input)) {
            val scheme = if (localhostPattern.matches(input) || ipv4Pattern.matches(input)) {
                "http://"
            } else {
                "https://"
            }
            return "$scheme$input"
        }
        val encoded = URLEncoder.encode(input, "UTF-8")
        return "${searchEngine.baseSearchUrl}$encoded"
    }

    fun extractDisplayHost(url: String): String {
        if (url.isBlank()) return ""
        return runCatching {
            val host = URI(url).host ?: return url
            host.removePrefix("www.")
        }.getOrDefault(url)
    }

    suspend fun fetchDuckDuckGoSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2 || isLikelyUrl(trimmed)) return@withContext emptyList()

        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val request = Request.Builder()
                .url("https://duckduckgo.com/ac/?q=$encoded")
                .header("User-Agent", "TXNova/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext emptyList()
                val array = JSONArray(body)
                val results = mutableListOf<String>()
                for (i in 0 until minOf(array.length(), 6)) {
                    val item = array.optJSONObject(i)
                    val phrase = item?.optString("phrase").orEmpty()
                    if (phrase.isNotBlank()) {
                        results.add(phrase)
                    }
                }
                results
            }
        }.getOrDefault(emptyList())
    }
}
