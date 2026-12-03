package app.squadup.modules.users

import app.squadup.config.currentUserId
import app.squadup.lib.PagedResponse
import app.squadup.lib.toPaged
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class UsersController(private val usersService: UsersService) {

    @PostMapping("/auth/register")
    fun register(@Valid @RequestBody body: RegisterRequest): AuthResponse =
        usersService.register(body)

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody body: LoginRequest): AuthResponse =
        usersService.login(body)

    @GetMapping("/me")
    fun getMe(): UserProfileDto =
        usersService.getSelf(currentUserId())

    @PutMapping("/me")
    fun updateMe(@Valid @RequestBody body: UpdateProfileRequest): UserProfileDto =
        usersService.updateProfile(currentUserId(), body)

    @GetMapping("/skills")
    fun getSkills(): List<SkillDto> =
        usersService.listSkills()

    @GetMapping("/meta")
    fun getMeta(): MetaResponse =
        usersService.getMeta()

    @GetMapping("/users")
    fun searchUsers(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) skill: String?,
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam(defaultValue = "20") limit: Int,
    ): PagedResponse<UserProfileDto> {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceIn(1, 50)
        val rows = usersService.search(q, skill, safePage, safeLimit)
        return toPaged(rows, safePage, safeLimit)
    }

    @GetMapping("/users/{id}")
    fun getUserById(@PathVariable id: UUID): UserProfileDto =
        usersService.getPublic(id)

    @PostMapping("/me/device-tokens")
    fun saveDeviceToken(@Valid @RequestBody body: DeviceTokenRequest) {
        usersService.saveDeviceToken(currentUserId(), body.token)
    }

    @DeleteMapping("/me/device-tokens/{token}")
    fun deleteDeviceToken(@PathVariable token: String) {
        usersService.deleteDeviceToken(currentUserId(), token)
    }
}
