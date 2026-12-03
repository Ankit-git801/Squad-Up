package app.squadup.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app")
data class AppProperties(
    val jwt: JwtProperties = JwtProperties(),
    val corsOrigins: String = "*",
    val llm: LlmProperties = LlmProperties(),
    val rateLimit: RateLimitProperties = RateLimitProperties(),
    val push: PushProperties = PushProperties(),
    val seedOnStartup: Boolean = true,
) {
    data class JwtProperties(
        val secret: String = "dev-only-secret-change-me-please-32-chars",
        val expiresInDays: Long = 7,
    )

    data class LlmProperties(
        val provider: String = "gemini",
        val geminiApiKey: String = "",
        val geminiModel: String = "gemini-flash-lite-latest",
        val groqApiKey: String = "",
        val anthropicApiKey: String = "",
        val xaiApiKey: String = "",
        val xaiModel: String = "grok-3-mini",
        val model: String = "",
        val anthropicModel: String = "claude-opus-5-5",
        val timeoutMs: Long = 20000,
    )

    data class RateLimitProperties(
        val agentRunsPerMinute: Int = 6,
    )

    data class PushProperties(
        val enabled: Boolean = true,
        val fcmCredentialsJson: String = "",
    )
}
