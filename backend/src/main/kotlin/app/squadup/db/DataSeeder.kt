package app.squadup.db

import app.squadup.config.AppProperties
import app.squadup.modules.ai.AiConciergeService
import app.squadup.modules.ai.GenerateProposalRequest
import app.squadup.modules.projects.CreateProjectRequest
import app.squadup.modules.projects.ProjectsRepository
import app.squadup.modules.projects.ProjectsService
import app.squadup.modules.projects.RoleInput
import app.squadup.modules.users.AvailabilitySlotDto
import app.squadup.modules.users.SkillInput
import app.squadup.modules.users.UpdateProfileRequest
import app.squadup.modules.users.UsersRepository
import app.squadup.modules.users.UsersService
import org.slf4j.LoggerFactory
import org.springframework.boot.CommandLineRunner
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class DataSeeder(
    private val jdbc: JdbcTemplate,
    private val properties: AppProperties,
    private val passwordEncoder: PasswordEncoder,
    private val usersRepo: UsersRepository,
    private val usersService: UsersService,
    private val projectsRepo: ProjectsRepository,
    private val projectsService: ProjectsService,
    private val aiService: AiConciergeService,
) : CommandLineRunner {

    private val log = LoggerFactory.getLogger(DataSeeder::class.java)

    override fun run(vararg args: String?) {
        if (!properties.seedOnStartup) {
            log.info("DataSeeder disabled by config")
            return
        }

        seedSkills()

        val demoEmail = "demo@squadup.app"
        if (usersRepo.findCredentialsByEmail(demoEmail) != null) {
            log.info("DataSeeder: Demo user already exists")
            return
        }

        log.info("DataSeeder: Seeding demo data...")

        // 1. Seed Demo Account
        val passHash = passwordEncoder.encode("demo1234")
        val demoUserId = usersRepo.create(
            name = "Demo Alex",
            email = demoEmail,
            passwordHash = passHash,
            githubUrl = "https://github.com/demo-alex",
            linkedinUrl = "https://www.linkedin.com/in/demo-alex/",
        )

        usersService.updateProfile(
            userId = demoUserId,
            input = UpdateProfileRequest(
                headline = "Senior Full-Stack Developer & Squad Lead",
                bio = "Passionate about Kotlin, Android Jetpack Compose, Spring Boot, and AI systems.",
                interests = listOf("ai", "fintech", "social"),
                experienceLevel = 5,
                skills = listOf(
                    SkillInput("Kotlin", 5),
                    SkillInput("Android", 5),
                    SkillInput("Spring Boot", 4),
                    SkillInput("PostgreSQL", 4),
                    SkillInput("Python", 3),
                ),
                availability = listOf(
                    AvailabilitySlotDto(0, 1), AvailabilitySlotDto(0, 2),
                    AvailabilitySlotDto(2, 1), AvailabilitySlotDto(2, 2),
                    AvailabilitySlotDto(4, 1), AvailabilitySlotDto(4, 2),
                    AvailabilitySlotDto(5, 0), AvailabilitySlotDto(5, 1),
                ),
            )
        )

        // 2. Seed Peer Accounts
        val peers = listOf(
            Triple("Alice Chen", "alice@squadup.app", "UI/UX Designer & Mobile Dev"),
            Triple("Bob Smith", "bob@squadup.app", "Backend Engineer & Cloud Architect"),
            Triple("Charlie Davis", "charlie@squadup.app", "ML Researcher & Data Scientist"),
            Triple("Diana Prince", "diana@squadup.app", "Product Manager & Mobile Dev"),
        )

        val peerIds = peers.map { (name, email, headline) ->
            val id = usersRepo.create(
                name = name,
                email = email,
                passwordHash = passHash,
                githubUrl = "https://github.com/${name.lowercase().replace(" ", "")}",
                linkedinUrl = "https://www.linkedin.com/in/${name.lowercase().replace(" ", "")}/",
            )
            usersService.updateProfile(
                userId = id,
                input = UpdateProfileRequest(
                    headline = headline,
                    bio = "Building high impact products with modern tech stacks.",
                    interests = listOf("ai", "healthtech", "gaming"),
                    experienceLevel = 4,
                    skills = listOf(
                        SkillInput("UI/UX Design", 5),
                        SkillInput("Kotlin", 4),
                        SkillInput("Machine Learning", 4),
                        SkillInput("Python", 4),
                    ),
                    availability = listOf(
                        AvailabilitySlotDto(1, 1), AvailabilitySlotDto(1, 2),
                        AvailabilitySlotDto(3, 1), AvailabilitySlotDto(3, 2),
                    )
                )
            )
            id
        }

        // 3. Seed Projects & Workspaces
        val proj1 = projectsService.createProject(
            ownerId = demoUserId,
            input = CreateProjectRequest(
                title = "Squad-Up Mobile App",
                domain = "ai",
                description = "Native Kotlin full-stack app for AI-powered developer squad matching and real-time collaboration.",
                teamSize = 4,
                roles = listOf(
                    RoleInput("Lead Android Developer", listOf("Kotlin", "Android")),
                    RoleInput("Backend Developer", listOf("Spring Boot", "PostgreSQL")),
                    RoleInput("UI/UX Designer", listOf("UI/UX Design")),
                ),
            )
        )

        val proj2 = projectsService.createProject(
            ownerId = peerIds[0],
            input = CreateProjectRequest(
                title = "AI Health Assistant",
                domain = "healthtech",
                description = "On-device health tracking and symptom advisor powered by local LLMs.",
                teamSize = 3,
                roles = listOf(
                    RoleInput("ML Engineer", listOf("Machine Learning", "Python")),
                    RoleInput("Mobile Engineer", listOf("Kotlin", "Android")),
                ),
            )
        )

        // 4. Seed AI Concierge Proposal
        aiService.generateProposal(
            userId = demoUserId,
            input = GenerateProposalRequest(
                goal = "Build high performance Android app team with Kotlin & ML experts",
                projectId = proj1.id,
                targetSkills = listOf("Kotlin", "Android", "UI/UX Design", "Machine Learning"),
            )
        )

        log.info("DataSeeder: Seeding completed successfully!")
    }

    private fun seedSkills() {
        val count = jdbc.queryForObject("SELECT COUNT(*) FROM skills", Int::class.java) ?: 0
        if (count > 0) return

        val skills = listOf(
            "Kotlin" to "Languages",
            "Java" to "Languages",
            "Python" to "Languages",
            "TypeScript" to "Languages",
            "Android" to "Mobile",
            "iOS" to "Mobile",
            "Jetpack Compose" to "Mobile",
            "Spring Boot" to "Backend",
            "PostgreSQL" to "Databases",
            "Redis" to "Databases",
            "Docker" to "DevOps",
            "Kubernetes" to "DevOps",
            "UI/UX Design" to "Design",
            "Figma" to "Design",
            "Machine Learning" to "AI/ML",
            "TensorFlow" to "AI/ML",
            "PyTorch" to "AI/ML",
        )

        for ((name, cat) in skills) {
            jdbc.update("INSERT INTO skills (name, category) VALUES (?, ?) ON CONFLICT DO NOTHING", name, cat)
        }
    }
}
