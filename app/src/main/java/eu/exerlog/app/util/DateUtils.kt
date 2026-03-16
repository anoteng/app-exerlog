package eu.exerlog.app.util

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateUtils {

    private val isoFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC)

    /**
     * Returns the current UTC time as ISO-8601 string without trailing 'Z',
     * e.g. "2025-03-15T14:30:00"
     */
    fun nowUtcIso(): String = isoFormatter.format(Instant.now())

    /**
     * Parses an ISO UTC string (with or without trailing Z) into an Instant.
     */
    fun parseUtc(s: String): Instant {
        val normalized = if (s.endsWith("Z")) s else "${s}Z"
        return Instant.parse(normalized)
    }

    /**
     * Formats the duration between two ISO UTC strings as "45m" or "1h 15m".
     */
    fun formatDuration(startedAt: String, completedAt: String): String {
        val start = parseUtc(startedAt)
        val end = parseUtc(completedAt)
        val totalMinutes = ChronoUnit.MINUTES.between(start, end).coerceAtLeast(0)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }
}
