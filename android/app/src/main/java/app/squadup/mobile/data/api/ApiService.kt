package app.squadup.mobile.data.api

import app.squadup.mobile.data.models.AddReactionRequest
import app.squadup.mobile.data.models.AgentProposalDto
import app.squadup.mobile.data.models.EditChannelMessageRequest
import app.squadup.mobile.data.models.RespondInviteRequest
import app.squadup.mobile.data.models.UpdateProjectRequest
import app.squadup.mobile.data.models.AuthResponse
import app.squadup.mobile.data.models.ChannelDto
import app.squadup.mobile.data.models.ChannelMessageDto
import app.squadup.mobile.data.models.CreateChannelRequest
import app.squadup.mobile.data.models.CreateProjectRequest
import app.squadup.mobile.data.models.DashboardSummaryDto
import app.squadup.mobile.data.models.GenerateProposalRequest
import app.squadup.mobile.data.models.JoinProjectResponse
import app.squadup.mobile.data.models.LoginRequest
import app.squadup.mobile.data.models.MetaResponse
import app.squadup.mobile.data.models.NotificationDto
import app.squadup.mobile.data.models.PagedProjectsResponse
import app.squadup.mobile.data.models.ProjectDto
import app.squadup.mobile.data.models.ProposalDecisionRequest
import app.squadup.mobile.data.models.RedraftProposalRequest
import app.squadup.mobile.data.models.RegisterRequest
import app.squadup.mobile.data.models.SendChannelMessageRequest
import app.squadup.mobile.data.models.SkillDto
import app.squadup.mobile.data.models.TeamDto
import app.squadup.mobile.data.models.UnreadCountResponse
import app.squadup.mobile.data.models.UpdateProfileRequest
import app.squadup.mobile.data.models.UserProfileDto
import app.squadup.mobile.data.models.WorkspaceDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<AuthResponse>

    @GET("me")
    suspend fun getMe(): Response<UserProfileDto>

    @PUT("me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): Response<UserProfileDto>

    @GET("meta")
    suspend fun getMeta(): Response<MetaResponse>

    @GET("skills")
    suspend fun getSkills(): Response<List<SkillDto>>

    // Projects
    @GET("projects")
    suspend fun searchProjects(
        @Query("domain") domain: String? = null,
        @Query("status") status: String? = null,
        @Query("q") q: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): Response<PagedProjectsResponse>

    @POST("projects")
    suspend fun createProject(@Body body: CreateProjectRequest): Response<ProjectDto>

    @GET("projects/{id}")
    suspend fun getProject(@Path("id") id: String): Response<ProjectDto>

    @POST("projects/{id}/join")
    suspend fun joinProject(@Path("id") id: String): Response<JoinProjectResponse>

    @POST("projects/join-code/{code}")
    suspend fun joinByCode(@Path("code") code: String): Response<JoinProjectResponse>

    @PUT("projects/{id}")
    suspend fun updateProject(@Path("id") id: String, @Body body: UpdateProjectRequest): Response<ProjectDto>

    @DELETE("projects/{id}")
    suspend fun deleteProject(@Path("id") id: String): Response<Unit>

    // Teams
    @GET("teams")
    suspend fun getMyTeams(): Response<List<TeamDto>>

    @GET("teams/{id}")
    suspend fun getTeam(@Path("id") id: String): Response<TeamDto>

    @POST("teams/{id}/members/respond")
    suspend fun respondInvite(@Path("id") teamId: String, @Body body: RespondInviteRequest): Response<TeamDto>

    @DELETE("teams/{id}/members/{userId}")
    suspend fun removeMember(@Path("id") teamId: String, @Path("userId") userId: String): Response<Unit>

    // SquadSpace Workspaces & Channels
    @GET("squadspace/workspaces")
    suspend fun getWorkspaces(): Response<List<WorkspaceDto>>

    @GET("squadspace/workspaces/{id}")
    suspend fun getWorkspace(@Path("id") id: String): Response<WorkspaceDto>

    @POST("squadspace/workspaces/{id}/channels")
    suspend fun createChannel(
        @Path("id") workspaceId: String,
        @Body body: CreateChannelRequest,
    ): Response<ChannelDto>

    @GET("squadspace/channels/{channelId}/messages")
    suspend fun getChannelMessages(
        @Path("channelId") channelId: String,
        @Query("limit") limit: Int = 50,
        @Query("before") before: String? = null,
    ): Response<List<ChannelMessageDto>>

    @POST("squadspace/channels/{channelId}/messages")
    suspend fun sendChannelMessage(
        @Path("channelId") channelId: String,
        @Body body: SendChannelMessageRequest,
    ): Response<ChannelMessageDto>

    @DELETE("squadspace/messages/{messageId}")
    suspend fun deleteChannelMessage(@Path("messageId") messageId: String): Response<Unit>

    @PUT("squadspace/messages/{messageId}")
    suspend fun editChannelMessage(
        @Path("messageId") messageId: String,
        @Body body: EditChannelMessageRequest,
    ): Response<ChannelMessageDto>

    @POST("squadspace/messages/{messageId}/reactions")
    suspend fun toggleReaction(
        @Path("messageId") messageId: String,
        @Body body: AddReactionRequest,
    ): Response<ChannelMessageDto>

    @POST("squadspace/channels/{channelId}/read")
    suspend fun markChannelRead(@Path("channelId") channelId: String): Response<Unit>

    // AI Concierge
    @POST("ai/proposals")
    suspend fun generateProposal(@Body body: GenerateProposalRequest): Response<AgentProposalDto>

    @GET("ai/proposals")
    suspend fun getProposals(): Response<List<AgentProposalDto>>

    @GET("ai/proposals/{id}")
    suspend fun getProposal(@Path("id") id: String): Response<AgentProposalDto>

    @POST("ai/proposals/{id}/decide")
    suspend fun decideProposal(
        @Path("id") id: String,
        @Body body: ProposalDecisionRequest,
    ): Response<AgentProposalDto>

    @POST("ai/proposals/{id}/redraft")
    suspend fun redraftProposal(
        @Path("id") id: String,
        @Body body: RedraftProposalRequest,
    ): Response<AgentProposalDto>

    // Notifications & Dashboard
    @GET("notifications")
    suspend fun getNotifications(@Query("limit") limit: Int = 20): Response<List<NotificationDto>>

    @GET("notifications/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountResponse>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): Response<Unit>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<Unit>

    @GET("dashboard")
    suspend fun getDashboard(): Response<DashboardSummaryDto>
}
