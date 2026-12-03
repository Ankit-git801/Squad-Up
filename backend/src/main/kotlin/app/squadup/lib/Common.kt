package app.squadup.lib

import app.squadup.config.AppException
import java.net.URI

object Domains {
    val ALL = listOf("fintech", "healthtech", "edtech", "ai", "climate", "gaming", "social", "ecommerce", "general")

    fun requireValid(domain: String): String {
        if (domain !in ALL) throw AppException.badRequest("Invalid domain: $domain")
        return domain
    }
}

object SocialUrls {
    private val GITHUB_HOSTS = setOf("github.com", "www.github.com")
    private val LINKEDIN_HOSTS = setOf("linkedin.com", "www.linkedin.com")
    private val GITHUB_PATH_RE = Regex("^/[A-Za-z0-9](?:[A-Za-z0-9-]{0,38})/?$")
    private val LINKEDIN_PATH_RE = Regex("^/in/[A-Za-z0-9._%-]{1,100}/?$")

    fun validateGitHubUrl(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return ""
        if (value.length > 200 || !isValidGitHub(value)) {
            throw AppException.badRequest("Enter a valid HTTPS GitHub profile URL (e.g. https://github.com/username)")
        }
        return value
    }

    fun validateLinkedInUrl(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return ""
        if (value.length > 250 || !isValidLinkedIn(value)) {
            throw AppException.badRequest("Enter a valid HTTPS LinkedIn profile URL (e.g. https://www.linkedin.com/in/username/)")
        }
        return value
    }

    private fun isValidGitHub(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme == "https" &&
            (uri.host?.lowercase() in GITHUB_HOSTS) &&
            uri.rawQuery == null &&
            uri.rawFragment == null &&
            GITHUB_PATH_RE.matches(uri.path ?: "")
    }.getOrDefault(false)

    private fun isValidLinkedIn(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme == "https" &&
            (uri.host?.lowercase() in LINKEDIN_HOSTS) &&
            uri.rawQuery == null &&
            uri.rawFragment == null &&
            LINKEDIN_PATH_RE.matches(uri.path ?: "")
    }.getOrDefault(false)
}

data class PagedResponse<T>(
    val items: List<T>,
    val page: Int,
    val limit: Int,
    val hasMore: Boolean,
)

fun <T> toPaged(rows: List<T>, page: Int, limit: Int): PagedResponse<T> {
    val hasMore = rows.size > limit
    val items = if (hasMore) rows.take(limit) else rows
    return PagedResponse(items = items, page = page, limit = limit, hasMore = hasMore)
}
