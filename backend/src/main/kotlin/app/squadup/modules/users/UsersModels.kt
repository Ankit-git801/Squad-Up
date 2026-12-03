package app.squadup.modules.users

import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.util.UUID

data class SkillDto(
    val id: Int,
    val name: String,
    val category: String,
)

data class UserSkillDto(
    val name: String,
    val category: String,
    val level: Int,
)

data class AvailabilitySlotDto(
    @field:Min(0) @field:Max(6)
    val day: Int,
    @field:Min(0) @field:Max(2)
    val slot: Int,
)

data class UserProfileDto(
    val id: UUID,
    val name: String,
    val email: String? = null,
    val headline: String,
    val bio: String,
    val githubUrl: String,
    val linkedinUrl: String,
    val interests: List<String>,
    val experienceLevel: Int,
    val skills: List<UserSkillDto>,
    val availability: List<AvailabilitySlotDto>,
)

data class SkillInput(
    @field:NotBlank @field:Size(min = 1, max = 40)
    val name: String,
    @field:Min(1) @field:Max(5)
    val level: Int = 3,
)

data class UpdateProfileRequest(
    @field:Size(min = 2, max = 80)
    val name: String? = null,
    @field:Size(max = 120)
    val headline: String? = null,
    @field:Size(max = 600)
    val bio: String? = null,
    @field:Size(max = 200)
    val githubUrl: String? = null,
    @field:Size(max = 250)
    val linkedinUrl: String? = null,
    @field:Size(max = 9)
    val interests: List<String>? = null,
    @field:Min(1) @field:Max(5)
    val experienceLevel: Int? = null,
    @field:Valid @field:Size(max = 20)
    val skills: List<SkillInput>? = null,
    @field:Valid @field:Size(max = 21)
    val availability: List<AvailabilitySlotDto>? = null,
)

data class DeviceTokenRequest(
    @field:NotBlank @field:Size(min = 10, max = 250)
    val token: String,
)

data class UserCredentials(
    val id: UUID,
    val passwordHash: String,
)

data class RegisterRequest(
    @field:NotBlank @field:Size(min = 2, max = 80)
    val name: String,
    @field:NotBlank @field:Email @field:Size(max = 255)
    val email: String,
    @field:NotBlank @field:Size(min = 6, max = 100)
    val password: String,
    @field:Size(max = 200)
    val githubUrl: String = "",
    @field:Size(max = 250)
    val linkedinUrl: String = "",
)

data class LoginRequest(
    @field:NotBlank @field:Email
    val email: String,
    @field:NotBlank
    val password: String,
)

data class AuthResponse(
    val token: String,
    val user: UserProfileDto,
)

data class MetaResponse(
    val domains: List<String>,
    val skillCategories: List<String>,
)
