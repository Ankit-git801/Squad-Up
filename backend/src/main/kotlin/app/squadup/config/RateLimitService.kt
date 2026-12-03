package app.squadup.config

import org.springframework.core.env.Environment
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class RateLimitService(
    private val properties: AppProperties,
    private val environment: Environment,
) {
    private val buckets = ConcurrentHashMap<String, MutableList<Long>>()

    private fun isTest(): Boolean = environment.activeProfiles.contains("test")

    fun checkAuth(key: String) = check("auth:$key", 10, "Too many attempts, try again in a minute")

    fun checkAgent(userId: String) =
        check("agent:$userId", properties.rateLimit.agentRunsPerMinute, "The concierge is busy, try again in a minute")

    fun checkOutreach(userId: String) =
        check("outreach:$userId", 20, "You are sending a lot of messages, try again in a minute")

    private fun check(bucketKey: String, limit: Int, message: String) {
        if (isTest()) return
        val now = System.currentTimeMillis()
        val cutoff = now - 60_000L
        val timestamps = buckets.computeIfAbsent(bucketKey) { mutableListOf() }
        if (buckets.size > MAX_BUCKETS) {
            // Bound memory: drop buckets with no activity in the last minute.
            buckets.entries.removeIf { (_, ts) -> synchronized(ts) { ts.all { it < cutoff } } }
        }
        synchronized(timestamps) {
            timestamps.removeIf { it < cutoff }
            if (timestamps.size >= limit) {
                throw AppException.rateLimited(message)
            }
            timestamps.add(now)
        }
    }

    companion object {
        private const val MAX_BUCKETS = 10_000
    }
}
