package app.squadup.modules.notifications

import app.squadup.modules.users.UsersRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class PushService(
    private val usersRepo: UsersRepository,
) {
    private val log = LoggerFactory.getLogger(PushService::class.java)

    fun sendPushNotification(userIds: List<UUID>, title: String, body: String, data: Map<String, String> = emptyMap()) {
        val tokens = usersRepo.deviceTokensFor(userIds)
        if (tokens.isEmpty()) return

        log.info("Sending push notification to ${tokens.size} tokens for users $userIds: title='$title'")
        // When FCM service account is provided, send real FCM payload here
    }
}
