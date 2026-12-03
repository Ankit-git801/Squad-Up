package app.squadup.modules.projects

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
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.http.HttpStatus
import java.util.UUID

@RestController
class ProjectsController(
    private val projectsService: ProjectsService,
) {

    @PostMapping("/projects")
    fun createProject(@Valid @RequestBody body: CreateProjectRequest): ProjectDto =
        projectsService.createProject(currentUserId(), body)

    @GetMapping("/projects")
    fun searchProjects(
        @RequestParam(required = false) domain: String?,
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) q: String?,
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam(defaultValue = "20") limit: Int,
    ): PagedResponse<ProjectDto> {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceIn(1, ProjectsService.MAX_PAGE_SIZE)
        val rows = projectsService.searchProjects(currentUserId(), domain, status, q, safePage, safeLimit)
        return toPaged(rows, safePage, safeLimit)
    }

    @GetMapping("/projects/{id}")
    fun getProject(@PathVariable id: UUID): ProjectDto =
        projectsService.getProject(currentUserId(), id)

    @PutMapping("/projects/{id}")
    fun updateProject(
        @PathVariable id: UUID,
        @Valid @RequestBody body: UpdateProjectRequest,
    ): ProjectDto = projectsService.updateProject(currentUserId(), id, body)

    @DeleteMapping("/projects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteProject(@PathVariable id: UUID) {
        projectsService.deleteProject(currentUserId(), id)
    }

    @PostMapping("/projects/{id}/join")
    fun joinProject(@PathVariable id: UUID): JoinProjectResponse =
        projectsService.joinProject(currentUserId(), id)

    @PostMapping("/projects/join-code/{code}")
    fun joinByCode(@PathVariable code: String): JoinProjectResponse =
        projectsService.joinByCode(currentUserId(), code)
}
