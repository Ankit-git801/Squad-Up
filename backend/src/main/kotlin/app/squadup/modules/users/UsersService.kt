package app.squadup.modules.users

import app.squadup.config.AppException
import app.squadup.config.JwtService
import app.squadup.config.RateLimitService
import app.squadup.lib.Domains
import app.squadup.lib.SocialUrls
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class UsersService(
    private val usersRepo: UsersRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
    private val rateLimit: RateLimitService,
) {

    @Transactional
    fun register(input: RegisterRequest): AuthResponse {
        val email = input.email.trim().lowercase()
        rateLimit.checkAuth("register:$email")
        if (usersRepo.findCredentialsByEmail(email) != null) {
            throw AppException.conflict("Email is already registered")
        }
        val passwordHash = passwordEncoder.encode(input.password)
        val githubUrl = SocialUrls.validateGitHubUrl(input.githubUrl)
        val linkedinUrl = SocialUrls.validateLinkedInUrl(input.linkedinUrl)

        val id = usersRepo.create(
            name = input.name.trim(),
            email = email,
            passwordHash = passwordHash,
            githubUrl = githubUrl,
            linkedinUrl = linkedinUrl,
        )

        val token = jwtService.signToken(id)
        val profile = usersRepo.findSelf(id)!!
        return AuthResponse(token, profile)
    }

    fun login(input: LoginRequest): AuthResponse {
        val email = input.email.trim().lowercase()
        rateLimit.checkAuth("login:$email")
        val credentials = usersRepo.findCredentialsByEmail(email)
            ?: throw AppException.unauthorized("Invalid email or password")

        if (!passwordEncoder.matches(input.password, credentials.passwordHash)) {
            throw AppException.unauthorized("Invalid email or password")
        }

        val token = jwtService.signToken(credentials.id)
        val profile = usersRepo.findSelf(credentials.id)!!
        return AuthResponse(token, profile)
    }

    fun getSelf(userId: UUID): UserProfileDto =
        usersRepo.findSelf(userId) ?: throw AppException.unauthorized("This account no longer exists, sign in again")

    fun getPublic(userId: UUID): UserProfileDto =
        usersRepo.findById(userId) ?: throw AppException.notFound("User")

    @Transactional
    fun updateProfile(userId: UUID, input: UpdateProfileRequest): UserProfileDto {
        val githubUrl = input.githubUrl?.let { SocialUrls.validateGitHubUrl(it) }
        val linkedinUrl = input.linkedinUrl?.let { SocialUrls.validateLinkedInUrl(it) }
        val interests = input.interests?.map { Domains.requireValid(it) }?.distinct()

        val skillRows: List<Pair<Int, Int>>? = input.skills?.let { requested ->
            val catalogue = usersRepo.allSkills().associateBy({ it.name.lowercase() }, { it.id })
            val unknown = requested.filter { !catalogue.containsKey(it.name.lowercase()) }.map { it.name }
            if (unknown.isNotEmpty()) {
                throw AppException.badRequest("Unknown skills: ${unknown.joinToString(", ")}")
            }
            requested.associate { catalogue.getValue(it.name.lowercase()) to it.level }.entries.map { it.key to it.value }
        }

        if (!usersRepo.lock(userId)) {
            throw AppException.unauthorized("This account no longer exists, sign in again")
        }

        usersRepo.updateFields(
            id = userId,
            name = input.name,
            headline = input.headline,
            bio = input.bio,
            interests = interests,
            experienceLevel = input.experienceLevel,
            githubUrl = githubUrl,
            linkedinUrl = linkedinUrl,
        )
        if (skillRows != null) usersRepo.replaceSkills(userId, skillRows)
        if (input.availability != null) usersRepo.replaceAvailability(userId, input.availability)

        return getSelf(userId)
    }

    fun search(q: String?, skill: String?, page: Int, limit: Int): List<UserProfileDto> =
        usersRepo.search(q, skill, limit, (page - 1) * limit)

    fun listSkills(): List<SkillDto> = usersRepo.allSkills()

    fun getMeta(): MetaResponse {
        val skills = listSkills()
        val categories = skills.map { it.category }.distinct().sorted()
        return MetaResponse(
            domains = Domains.ALL,
            skillCategories = categories,
        )
    }

    fun saveDeviceToken(userId: UUID, token: String) = usersRepo.saveDeviceToken(userId, token)

    fun deleteDeviceToken(userId: UUID, token: String) = usersRepo.deleteDeviceToken(userId, token)
}
