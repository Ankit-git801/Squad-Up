package app.squadup.config

import app.squadup.modules.squadspace.SquadSpaceService
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Lazy
import org.springframework.messaging.MessagingException
import java.util.UUID
import org.springframework.messaging.Message
import org.springframework.messaging.MessageChannel
import org.springframework.messaging.simp.config.ChannelRegistration
import org.springframework.messaging.simp.config.MessageBrokerRegistry
import org.springframework.messaging.simp.stomp.StompCommand
import org.springframework.messaging.simp.stomp.StompHeaderAccessor
import org.springframework.messaging.support.ChannelInterceptor
import org.springframework.messaging.support.MessageHeaderAccessor
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker
import org.springframework.web.socket.config.annotation.StompEndpointRegistry
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer

@Configuration
@EnableWebSocketMessageBroker
class WebSocketConfig(
    private val jwtService: JwtService,
    // @Lazy breaks the cycle: SquadSpaceService needs the SimpMessagingTemplate this config creates.
    @Lazy private val squadSpaceService: SquadSpaceService,
) : WebSocketMessageBrokerConfigurer {

    override fun configureMessageBroker(registry: MessageBrokerRegistry) {
        registry.enableSimpleBroker("/topic", "/queue")
        registry.setApplicationDestinationPrefixes("/app")
    }

    override fun registerStompEndpoints(registry: StompEndpointRegistry) {
        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("*")
            .withSockJS()
        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("*")
    }

    override fun configureClientInboundChannel(registration: ChannelRegistration) {
        registration.interceptors(object : ChannelInterceptor {
            override fun preSend(message: Message<*>, channel: MessageChannel): Message<*> {
                val accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor::class.java)
                if (accessor != null && StompCommand.CONNECT == accessor.command) {
                    val authHeader = accessor.getFirstNativeHeader("Authorization")
                        ?: accessor.getFirstNativeHeader("token")
                    val rawToken = when {
                        authHeader?.startsWith("Bearer ", ignoreCase = true) == true -> authHeader.substring(7).trim()
                        authHeader != null -> authHeader.trim()
                        else -> null
                    }
                    val userId = rawToken?.takeIf { it.isNotEmpty() }?.let { jwtService.verifyUserId(it) }
                        ?: throw MessagingException("Unauthorized: a valid token is required to connect")
                    accessor.user = UsernamePasswordAuthenticationToken(userId, null, emptyList())
                }
                if (accessor != null && StompCommand.SUBSCRIBE == accessor.command) {
                    // Topics carry private team chat, so every subscription is checked against membership.
                    val userId = (accessor.user as? UsernamePasswordAuthenticationToken)?.principal as? UUID
                        ?: throw MessagingException("Unauthorized")
                    val destination = accessor.destination.orEmpty()
                    if (!squadSpaceService.canSubscribe(destination, userId)) {
                        throw MessagingException("Forbidden: not a member of $destination")
                    }
                }
                if (accessor != null && StompCommand.SEND == accessor.command) {
                    // No client-to-server message handlers exist; reject direct publishes to broker topics.
                    throw MessagingException("Sending over STOMP is not supported; use the REST API")
                }
                return message
            }
        })
    }
}
