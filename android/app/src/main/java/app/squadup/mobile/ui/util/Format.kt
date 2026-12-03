package app.squadup.mobile.ui.util

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFmt = DateTimeFormatter.ofPattern("d MMM")
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

/** "just now", "5m", "3h", "2d", or a date for anything older than a week. */
fun relativeTime(iso: String): String {
    val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return ""
    val d = Duration.between(instant, Instant.now())
    return when {
        d.toMinutes() < 1 -> "just now"
        d.toMinutes() < 60 -> "${d.toMinutes()}m ago"
        d.toHours() < 24 -> "${d.toHours()}h ago"
        d.toDays() < 7 -> "${d.toDays()}d ago"
        else -> dateFmt.format(instant.atZone(ZoneId.systemDefault()))
    }
}

fun clockTime(iso: String): String =
    runCatching { timeFmt.format(Instant.parse(iso).atZone(ZoneId.systemDefault())) }.getOrDefault("")

fun prettyDomain(domain: String): String = when (domain) {
    "ai" -> "AI"
    "fintech" -> "FinTech"
    "healthtech" -> "HealthTech"
    "edtech" -> "EdTech"
    "ecommerce" -> "E-commerce"
    else -> domain.replaceFirstChar { it.uppercase() }
}

val DOMAINS = listOf("ai", "fintech", "healthtech", "edtech", "climate", "gaming", "social", "ecommerce", "general")
