package app.squadup.modules.health

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthController(private val jdbc: JdbcTemplate) {
    @GetMapping("/health")
    fun health(): Map<String, Boolean> {
        jdbc.queryForObject("SELECT 1", Int::class.java)
        return mapOf("ok" to true)
    }
}
