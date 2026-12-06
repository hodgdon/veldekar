package com.veldekar.buildlogic.log

import java.util.Locale

internal class MarkdownUtil {

    // Escape stray angle brackets in markdown body while preserving valid HTML tags/comments/doctype and blockquote markers.
    fun escapeAngleBracketsExceptTags(s: String): String {
        if (s.isEmpty()) return s

        // First, escape HTML entities while preserving blockquote markers and HTML tags
        val lines = s.split("\n")
        val processedLines = lines.map { line ->
            escapeLinePreservingBlockquote(line)
        }
        return processedLines.joinToString("\n")
    }

    private fun escapeLinePreservingBlockquote(line: String): String {
        if (line.isEmpty()) return line

        // Check if line starts with blockquote marker (> followed by space or >)
        val blockquoteMatch = Regex("^(>+\\s*)").find(line)

        if (blockquoteMatch != null) {
            // Preserve the blockquote marker and escape the rest of the line
            val markerEnd = blockquoteMatch.range.last + 1
            val marker = line.substring(0, markerEnd)
            val rest = line.substring(markerEnd)
            return marker + escapeAngleBracketsInSegment(rest)
        } else {
            // No blockquote marker, escape the whole line
            return escapeAngleBracketsInSegment(line)
        }
    }

    private fun escapeAngleBracketsInSegment(segment: String): String {
        if (segment.isEmpty()) return segment

        // Regex matches HTML comments, DOCTYPE/declarations, or start/end tags with optional attributes.
        val tagRegex = Regex("(?s)<!--.*?-->|<![^>]*>|<\\s*/?\\s*[A-Za-z][A-Za-z0-9:-]*(?:\\s+[^>]*?)?>")
        val sb = StringBuilder()
        var lastIndex = 0
        val matches = tagRegex.findAll(segment)
        for (m in matches) {
            val start = m.range.first
            val end = m.range.last + 1
            // Escape the text between lastIndex and start
            if (start > lastIndex) {
                val text = segment.substring(lastIndex, start)
                sb.append(text.replace("<", "&lt;").replace(">", "&gt;"))
            }
            // Decide whether to keep the matched tag unescaped or escape it.
            val matched = segment.substring(start, end)
            val trimmed = matched.trimStart()
            // If it's a comment or declaration (starts with <!-- or <! or <?), keep it.
            if (trimmed.startsWith("<!--") || trimmed.startsWith("<!") || trimmed.startsWith("<?")) {
                sb.append(matched)
            } else {
                // Otherwise, extract the tag name and check ALLOWED_TAGS
                val tagNameMatch = Regex("^<\\s*/?\\s*([A-Za-z][A-Za-z0-9:-]*)").find(matched)
                val tagName = tagNameMatch?.groups?.get(1)?.value?.lowercase(Locale.ROOT)
                if (tagName != null && ALLOWED_TAGS.contains(tagName)) {
                    sb.append(matched)
                } else {
                    // Not an allowed tag -> escape the angle brackets of the matched text
                    sb.append(matched.replace("<", "&lt;").replace(">", "&gt;"))
                }
            }
            lastIndex = end
        }
        if (lastIndex < segment.length) {
            val tail = segment.substring(lastIndex)
            sb.append(tail.replace("<", "&lt;").replace(">", "&gt;"))
        }
        return sb.toString()
    }

    companion object {
        private val ALLOWED_TAGS = setOf(
            "a", "abbr", "address", "area", "article", "aside", "audio", "b", "bdi", "bdo",
            "blockquote", "br", "button", "canvas", "caption", "cite", "code", "col", "colgroup",
            "datalist", "dd", "del", "details", "dfn", "dialog", "div", "dl", "dt", "em", "embed",
            "fieldset", "figcaption", "figure", "footer", "form", "h1", "h2", "h3", "h4", "h5",
            "h6", "head", "header", "hr", "html", "i", "iframe", "img", "input", "ins", "kbd",
            "label", "legend", "li", "link", "main", "map", "mark", "meta", "meter", "nav",
            "noscript", "object", "ol", "optgroup", "option", "output", "p", "param", "picture",
            "pre", "progress", "q", "rp", "rt", "ruby", "s", "samp", "script", "section", "select",
            "small", "source", "span", "strong", "style", "sub", "summary", "sup", "svg", "table",
            "tbody", "td", "template", "textarea", "tfoot", "th", "thead", "time", "title", "tr",
            "track", "u", "ul", "var", "video", "wbr", "path", "g", "rect", "circle", "line"
        )
    }
}
