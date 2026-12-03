package app.squadup.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

@Component
class JwtAuthFilter(private val jwtService: JwtService) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val header = request.getHeader("Authorization").orEmpty()
        if (header.startsWith("Bearer ", ignoreCase = true)) {
            val token = header.substring(7).trim()
            val userId = if (token.isNotEmpty()) jwtService.verifyUserId(token) else null
            if (userId != null) {
                val auth = UsernamePasswordAuthenticationToken(userId, null, emptyList())
                SecurityContextHolder.getContext().authentication = auth
            }
        }
        filterChain.doFilter(request, response)
    }
}

fun currentUserId(): UUID {
    val auth = SecurityContextHolder.getContext().authentication
        ?: throw AppException.unauthorized("Sign in required")
    return (auth.principal as? UUID) ?: throw AppException.unauthorized("Invalid session, sign in again")
}
