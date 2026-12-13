package com.veldekar.buildlogic.log

internal class MarkdownUtil {

    // Escape stray angle brackets in markdown body while preserving blockquote markers.
    fun escapeAngleBracketsExceptTags(s: String): String {
        if (s.isEmpty()) return s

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

        return if (blockquoteMatch != null) {
            val markerEnd = blockquoteMatch.range.last + 1
            val marker = line.substring(0, markerEnd)
            val rest = line.substring(markerEnd)
            marker + rest.replace("<", "&lt;").replace(">", "&gt;")
        } else {
            line.replace("<", "&lt;").replace(">", "&gt;")
        }
    }
}
