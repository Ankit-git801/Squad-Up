package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class UserSkillDto(
    val name: String = "",
    val category: String = "",
    val level: Int = 3,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class AvailabilitySlotDto(
    val day: Int = 0,
    val slot: Int = 0,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class UserProfileDto(
    val id: String = "",
    val name: String = "",
    val email: String? = null,
    val headline: String = "",
    val bio: String = "",
    val githubUrl: String = "",
    val linkedinUrl: String = "",
    val interests: List<String> = emptyList(),
    val experienceLevel: Int = 1,
    val skills: List<UserSkillDto> = emptyList(),
    val availability: List<AvailabilitySlotDto> = emptyList(),
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val githubUrl: String = "",
    val linkedinUrl: String = "",
)

data class LoginRequest(
    val email: String,
    val password: String,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class AuthResponse(
    val token: String = "",
    val user: UserProfileDto = UserProfileDto(),
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class SkillDto(
    val id: Int = 0,
    val name: String = "",
    val category: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class MetaResponse(
    val domains: List<String> = emptyList(),
    val skillCategories: List<String> = emptyList(),
)

data class SkillInput(
    val name: String,
    val level: Int = 3,
)

data class UpdateProfileRequest(
    val name: String? = null,
    val headline: String? = null,
    val bio: String? = null,
    val githubUrl: String? = null,
    val linkedinUrl: String? = null,
    val interests: List<String>? = null,
    val experienceLevel: Int? = null,
    val skills: List<SkillInput>? = null,
    val availability: List<AvailabilitySlotDto>? = null,
)
