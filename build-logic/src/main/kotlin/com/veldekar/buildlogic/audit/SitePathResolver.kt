package com.veldekar.buildlogic.audit

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

class SitePathResolver(
    siteUrl: String,
    private val exportedFiles: Set<String>,
) {
    private val normalizedOrigin: String = siteUrl.trim().trimEnd('/').lowercase(Locale.ROOT)
    private val originHost: String? = runCatching { URI(normalizedOrigin).host?.lowercase(Locale.ROOT) }.getOrNull()

    sealed interface ResolveResult {
        data class Matched(val path: String) : ResolveResult
        data class Dangling(val normalizedPath: String) : ResolveResult
        data object Ignored : ResolveResult
    }

    fun resolve(rawUrl: String, fromFile: String): ResolveResult {
        val trimmed = rawUrl.trim()
        val stripped = stripOriginIfLocal(trimmed) ?: return ResolveResult.Ignored
        val withoutFragment = stripped.substringBefore('#').substringBefore('?')
        val decoded = decodePercentEscapes(withoutFragment)

        val candidate = normalizePath(decoded, fromFile) ?: return ResolveResult.Ignored
        val matchedPath = lookupExported(candidate)
        return if (matchedPath != null) {
            ResolveResult.Matched(matchedPath)
        } else {
            ResolveResult.Dangling(candidate.trimEnd('/'))
        }
    }

    private fun stripOriginIfLocal(url: String): String? {
        if (url.isEmpty() || url.startsWith("#") || url.startsWith("//")) {
            return null
        }
        val lower = url.lowercase(Locale.ROOT)
        if (IGNORED_SCHEMES.any { scheme -> lower.startsWith(scheme) }) {
            return null
        }
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            val uri = runCatching { URI(url) }.getOrNull() ?: return null
            val host = uri.host?.lowercase(Locale.ROOT)
            if (host == null || originHost == null || host != originHost) {
                return null
            }
            val rawPath = uri.rawPath.orEmpty()
            return rawPath.ifEmpty { "/" }
        }
        return url
    }

    private fun normalizePath(path: String, fromFile: String): String? {
        if (path.isEmpty() || path == "/") {
            return "index.html"
        }
        val combined = if (path.startsWith("/")) {
            path.removePrefix("/")
        } else {
            val parent = fromFile.substringBeforeLast('/', missingDelimiterValue = "")
            if (parent.isEmpty()) path else "$parent/$path"
        }
        val hadTrailingSlash = path.endsWith("/")
        val segments = mutableListOf<String>()
        for (segment in combined.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> {
                    if (segments.isEmpty()) return null
                    segments.removeAt(segments.lastIndex)
                }
                else -> segments.add(segment)
            }
        }
        if (segments.isEmpty()) {
            return "index.html"
        }
        val joined = segments.joinToString("/")
        return if (hadTrailingSlash) "$joined/" else joined
    }

    private fun lookupExported(candidate: String): String? {
        if (candidate in exportedFiles) {
            return candidate
        }
        val clean = candidate.trimEnd('/')
        if (clean.isEmpty()) {
            return if ("index.html" in exportedFiles) "index.html" else null
        }
        val candidates = listOf(clean, "$clean.html", "$clean/index.html")
        return candidates.firstOrNull { option -> option in exportedFiles }
    }

    companion object {
        private val IGNORED_SCHEMES = listOf("mailto:", "tel:", "data:", "javascript:", "blob:", "about:")
        private val PERCENT_SEQUENCE_REGEX = Regex("(?:%[0-9A-Fa-f]{2})+")

        internal fun decodePercentEscapes(input: String): String {
            if (!input.contains('%')) {
                return input
            }
            return PERCENT_SEQUENCE_REGEX.replace(input) { match ->
                runCatching {
                    URLDecoder.decode(match.value, StandardCharsets.UTF_8.name())
                }.getOrDefault(match.value)
            }
        }

        fun globMatches(pattern: String, path: String): Boolean {
            val regex = globToRegex(pattern.removePrefix("/"))
            return regex.matches(path.removePrefix("/"))
        }

        private fun globToRegex(pattern: String): Regex {
            val sb = StringBuilder("^")
            var index = 0
            while (index < pattern.length) {
                val ch = pattern[index]
                when {
                    ch == '*' && index + 1 < pattern.length && pattern[index + 1] == '*' -> {
                        if (index + 2 < pattern.length && pattern[index + 2] == '/') {
                            sb.append("(?:.*/)?")
                            index += 3
                        } else {
                            sb.append(".*")
                            index += 2
                        }
                    }
                    ch == '*' -> {
                        sb.append("[^/]*")
                        index++
                    }
                    ch == '?' -> {
                        sb.append("[^/]")
                        index++
                    }
                    else -> {
                        sb.append(Regex.escape(ch.toString()))
                        index++
                    }
                }
            }
            sb.append("$")
            return Regex(sb.toString())
        }
    }
}
