package com.monarch.mat.feature.models

import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val SIZE_UNITS = arrayOf("B", "KB", "MB", "GB", "TB")

/**
 * Human-readable file size with one decimal, e.g. `4.3 GB`.
 *
 * [Locale.ROOT] keeps the decimal point stable across device locales, which is
 * what the unit tests (and log scraping) expect.
 */
internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes ${SIZE_UNITS[0]}"
    var value = bytes.toDouble() / 1024.0
    var unit = 1
    while (value >= 1024.0 && unit < SIZE_UNITS.lastIndex) {
        value /= 1024.0
        unit++
    }
    return String.format(Locale.ROOT, "%.1f %s", value, SIZE_UNITS[unit])
}

/** Medium-length local date, e.g. `25 Oct 2026`. */
internal fun formatModified(epochMillis: Long): String =
    if (epochMillis <= 0L) "" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(epochMillis))