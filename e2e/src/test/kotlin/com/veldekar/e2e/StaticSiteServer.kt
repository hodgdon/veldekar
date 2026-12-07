package com.veldekar.e2e

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors

internal class StaticSiteServer(siteDir: Path) : AutoCloseable {
    private val normalizedDir: Path = siteDir.toAbsolutePath().normalize()
    private val isProductionDist: Boolean =
        Files.isRegularFile(normalizedDir.resolve("veldekar.js")) &&
            Files.isDirectory(normalizedDir.resolve("public"))
    private val publicDir: Path =
        if (isProductionDist) normalizedDir.resolve("public").normalize() else normalizedDir
    private val executor = Executors.newCachedThreadPool()
    private val server: HttpServer

    val baseUrl: String

    init {
        require(Files.isDirectory(publicDir)) {
            "Site directory does not exist: $normalizedDir"
        }
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/", ::handleRequest)
        server.executor = executor
        server.start()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    private fun handleRequest(exchange: HttpExchange) {
        val method = exchange.requestMethod.uppercase()
        if (method != "GET" && method != "HEAD") {
            sendEmpty(exchange, 405)
            return
        }

        val rawPath = exchange.requestURI.rawPath ?: "/"
        val decodedPath = URLDecoder.decode(rawPath, StandardCharsets.UTF_8)
        val relativePath = decodedPath.removePrefix("/")
        if (isProductionDist && relativePath == "api/kobweb-status") {
            sendEmpty(exchange, 204)
            return
        }
        val targetFile = resolveFile(relativePath)

        if (targetFile == null || !Files.isRegularFile(targetFile)) {
            sendEmpty(exchange, 404)
            return
        }

        val bytes = Files.readAllBytes(targetFile)
        exchange.responseHeaders.set("Content-Type", contentTypeFor(targetFile.fileName.toString()))
        exchange.responseHeaders.set("Cache-Control", "no-store")
        if (method == "HEAD") {
            exchange.sendResponseHeaders(200, -1L)
        } else {
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
    }

    private fun resolveFile(relativePath: String): Path? {
        if (isProductionDist && relativePath == "veldekar.js") {
            return normalizedDir.resolve("veldekar.js").normalize()
        }
        if (isProductionDist && relativePath == "veldekar.js.map") {
            return normalizedDir.resolve("veldekar.js.map").normalize()
        }

        val candidate = if (relativePath.isEmpty()) {
            publicDir.resolve("index.html").normalize()
        } else {
            publicDir.resolve(relativePath).normalize()
        }

        if (!candidate.startsWith(publicDir)) {
            return null
        }

        if (Files.isRegularFile(candidate)) {
            return candidate
        }

        if (Files.isDirectory(candidate)) {
            val indexInDir = candidate.resolve("index.html").normalize()
            if (Files.isRegularFile(indexInDir)) {
                return indexInDir
            }
        }

        val hasExtension = relativePath.substringAfterLast('/').contains('.')
        if (hasExtension) {
            return null
        }

        return if (isProductionDist) {
            publicDir.resolve("index.html").normalize()
        } else {
            val htmlFile = publicDir.resolve("$relativePath.html").normalize()
            if (htmlFile.startsWith(publicDir) && Files.isRegularFile(htmlFile)) htmlFile else null
        }
    }

    private fun sendEmpty(exchange: HttpExchange, status: Int) {
        exchange.sendResponseHeaders(status, -1L)
        exchange.close()
    }

    override fun close() {
        server.stop(0)
        executor.shutdownNow()
    }

    private companion object {
        fun contentTypeFor(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
            "html" -> "text/html; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "svg" -> "image/svg+xml"
            "webp" -> "image/webp"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "json", "map" -> "application/json; charset=utf-8"
            "xml" -> "application/xml; charset=utf-8"
            "txt" -> "text/plain; charset=utf-8"
            "mp4" -> "video/mp4"
            "woff2" -> "font/woff2"
            "ico" -> "image/x-icon"
            else -> "application/octet-stream"
        }
    }
}
