package com.veldekar.buildlogic.log

import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char

private val dateFormat = LocalDate.Format {
    year()
    char('_')
    monthNumber(Padding.ZERO)
    char('_')
    day(Padding.ZERO)
}

private fun JsonLog.DndSession.route(): String {
    return "log_" + dateFormat.format(date)
}

internal fun JsonLog.DndSession.routePath(): String {
    return "/" + dateFormat.format(date).replace('_', '-')
}

internal fun JsonLog.DndSession.markdownFileName(): String = route() + ".md"
