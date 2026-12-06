package com.veldekar.buildlogic.srd

object SrdMarkdownGenerator {
    fun generateSpellMarkdown(srdSpell: SrdSpell): String = buildString {
        fun appendLines(lines: List<String>) {
            lines.forEachIndexed { index, line ->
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
