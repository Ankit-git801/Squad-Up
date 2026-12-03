package app.squadup.config

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Service
class JwtService(private val properties: AppProperties) {
    private val key: SecretKey by lazy {
        val raw = properties.jwt.secret.toByteArray(StandardCharsets.UTF_8)
        val padded = if (raw.size >= 32) raw else raw.copyOf(32)
        Keys.hmacShaKeyFor(padded)
    }

    fun signToken(userId: UUID): String {
        val now = Instant.now()
        val exp = now.plus(properties.jwt.expiresInDays, ChronoUnit.DAYS)
        return Jwts.builder()
            .subject(userId.toString())
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .signWith(key, Jwts.SIG.HS256)
            .compact()
    }

    fun verifyUserId(token: String): UUID? = runCatching {
        val claims = Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .payload
        UUID.fromString(claims.subject)
    }.getOrNull()
}
