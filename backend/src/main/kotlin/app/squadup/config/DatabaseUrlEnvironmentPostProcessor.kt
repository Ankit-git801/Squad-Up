package app.squadup.config

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.springframework.boot.SpringApplication
import org.springframework.boot.env.EnvironmentPostProcessor
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Normalizes Render's `DATABASE_URL` (`postgresql://user:pass@host[:port]/db`) into Spring JDBC
 * properties, or starts an embedded PostgreSQL instance automatically for zero-install local dev/tests.
 */
class DatabaseUrlEnvironmentPostProcessor : EnvironmentPostProcessor {

    override fun postProcessEnvironment(environment: ConfigurableEnvironment, application: SpringApplication) {
        if (environment.propertySources.contains(PROPERTY_SOURCE_NAME)) return

        val existingJdbcUrl = environment.getProperty("spring.datasource.url")?.trim().orEmpty()
        if (existingJdbcUrl.isNotEmpty()) return

        val databaseUrl = environment.getProperty("DATABASE_URL")?.trim().orEmpty()
        if (databaseUrl.isNotEmpty()) {
            val props = parseDatabaseUrl(databaseUrl)
            environment.propertySources.addFirst(MapPropertySource(PROPERTY_SOURCE_NAME, props))
            return
        }

        val activeProfiles = environment.activeProfiles.toSet()
        if (activeProfiles.contains("prod")) {
            throw IllegalStateException("Refusing to start in prod without DATABASE_URL or spring.datasource.url")
        }

        val pg = EmbeddedHolder.getOrStart()
        val jdbcUrl = pg.getJdbcUrl("postgres", "postgres")
        environment.propertySources.addFirst(
            MapPropertySource(
                PROPERTY_SOURCE_NAME,
                mapOf(
                    "spring.datasource.url" to jdbcUrl,
                    "spring.datasource.username" to "postgres",
                    "spring.datasource.password" to "postgres",
                ),
            ),
        )
    }

    private fun parseDatabaseUrl(raw: String): Map<String, Any> {
        if (raw.startsWith("jdbc:")) {
            return mapOf("spring.datasource.url" to raw)
        }
        val normalized = if (raw.startsWith("postgres://")) "postgresql://" + raw.removePrefix("postgres://") else raw
        val uri = URI(normalized)
        val userInfo = uri.userInfo ?: ""
        val parts = userInfo.split(":", limit = 2)
        val username = parts.getOrNull(0)?.let { URLDecoder.decode(it, StandardCharsets.UTF_8) }.orEmpty()
        val password = parts.getOrNull(1)?.let { URLDecoder.decode(it, StandardCharsets.UTF_8) }.orEmpty()
        val portPart = if (uri.port > 0) ":${uri.port}" else ""
        val queryPart = if (!uri.rawQuery.isNullOrBlank()) "?${uri.rawQuery}" else ""
        val jdbcUrl = "jdbc:postgresql://${uri.host}$portPart${uri.path}$queryPart"

        val result = mutableMapOf<String, Any>("spring.datasource.url" to jdbcUrl)
        if (username.isNotEmpty()) result["spring.datasource.username"] = username
        if (password.isNotEmpty()) result["spring.datasource.password"] = password
        return result
    }

    private object EmbeddedHolder {
        @Volatile
        private var instance: EmbeddedPostgres? = null

        fun getOrStart(): EmbeddedPostgres {
            instance?.let { return it }
            synchronized(this) {
                instance?.let { return it }
                val started = EmbeddedPostgres.builder().start()
                Runtime.getRuntime().addShutdownHook(Thread {
                    runCatching { started.close() }
                })
                instance = started
                return started
            }
        }
    }

    companion object {
        private const val PROPERTY_SOURCE_NAME = "squadupDatabaseUrl"
    }
}
