package com.veldekar.buildlogic.srd

object SrdMarkdownGenerator {
    private val atxHeadingRegex = Regex("""^(\s*)(#{1,6})(\s+.*)$""")

    fun generateSpellMarkdown(srdSpell: SrdSpell): String = buildString {
        val allLines = srdSpell.desc + srdSpell.higherLevel.orEmpty()
        val minHeadingLevel = allLines.mapNotNull { line ->
            atxHeadingRegex.matchEntire(line)?.groupValues?.get(2)?.length
        }.minOrNull()

        fun normalizeHeading(line: String): String {
            if (minHeadingLevel == null) return line
            val match = atxHeadingRegex.matchEntire(line) ?: return line
            val indent = match.groupValues[1]
            val currentLevel = match.groupValues[2].length
            val rest = match.groupValues[3]
            val targetLevel = (currentLevel - minHeadingLevel + 2).coerceIn(2, 6)
            return "$indent${"#".repeat(targetLevel)}$rest"
        }

        fun appendLines(lines: List<String>) {
            lines.forEachIndexed { index, rawLine ->
                val line = normalizeHeading(rawLine)
                appendLine(line)
                val nextLine = lines.getOrNull(index + 1)

                val isCurrentTable = line.trim().startsWith("|")
                val isNextTable = nextLine?.trim()?.startsWith("|") ?: false
                val isCurrentEmpty = line.isBlank()
                val isNextEmpty = nextLine?.isBlank() ?: false

                // Don't add extra newline if:
                // 1. We are between two table lines
                // 2. The current or next line is already empty
                if (nextLine != null && !(isCurrentTable && isNextTable) && !isCurrentEmpty && !isNextEmpty) {
                    appendLine()
                }
            }
        }

        appendLines(srdSpell.desc)

        if (!srdSpell.higherLevel.isNullOrEmpty()) {
            appendLine()
            append("**At Higher Levels.** ")
            appendLines(srdSpell.higherLevel)
        }
    }
}
