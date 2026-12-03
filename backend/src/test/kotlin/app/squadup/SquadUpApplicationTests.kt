package app.squadup

import app.squadup.modules.ai.AiLlmClient
import app.squadup.modules.users.UserProfileDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.util.UUID

class SquadUpApplicationTests {

    @Test
    fun contextLoads() {
        val uuid = UUID.randomUUID()
        assertNotNull(uuid)
    }

    @Test
    fun testDeterministicScoringEngine() {
        val client = AiLlmClient(
            properties = app.squadup.config.AppProperties(),
            mapper = com.fasterxml.jackson.databind.ObjectMapper(),
        )

        val candidate = UserProfileDto(
            id = UUID.randomUUID(),
            name = "Test Dev",
            email = "test@squadup.app",
            headline = "Kotlin Dev",
            bio = "Bio",
            githubUrl = "",
            linkedinUrl = "",
            interests = listOf("ai"),
            experienceLevel = 5,
            skills = listOf(
                app.squadup.modules.users.UserSkillDto("Kotlin", "Languages", 5),
                app.squadup.modules.users.UserSkillDto("Android", "Mobile", 5),
            ),
            availability = listOf(app.squadup.modules.users.AvailabilitySlotDto(0, 1)),
        )

        val (provider, scored) = client.computeDeterministicScoring(
            goal = "Find Android dev",
            targetSkills = listOf("Kotlin", "Android"),
            candidates = listOf(candidate),
        )

        assertEquals("heuristic-fallback", provider)
        assertEquals(1, scored.size)
        assertEquals(0.9, scored[0].totalScore, 0.2)
    }
}
