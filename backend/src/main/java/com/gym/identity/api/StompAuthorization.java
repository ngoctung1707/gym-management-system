package com.gym.identity.api;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.identity.CurrentUser;
import com.gym.identity.TopicPermission;
import com.gym.identity.application.AuthenticatedUser;
import com.gym.identity.application.SessionService;
import java.security.Principal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.lang.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.ExecutorChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/**
 * Bảo vệ {@code /ws}; {@link EndpointAuthorization} chỉ xét controller. CONNECT phải có access token, SUBSCRIBE phải có
 * quyền của kênh, SEND bị từ chối.
 *
 * <p>Kết nối sống lâu hơn access token, nên phiên và quyền được đọc lại từ CSDL trước mỗi tin gửi đi: khóa tài khoản, đăng
 * xuất, đổi mật khẩu có hiệu lực ngay, như với HTTP.
 */
@Component
class StompAuthorization {

    private static final String AUTHORIZATION = "Authorization";
    private static final String BEARER = "Bearer ";
    private static final byte[] EMPTY = new byte[0];

    private final SessionService sessions;
    private final Map<String, String> permissionByTopic;
    /** Theo id của kết nối WebSocket. */
    private final Map<String, CurrentUser> connections = new ConcurrentHashMap<>();

    StompAuthorization(SessionService sessions, ObjectProvider<TopicPermission> topics) {
        this.sessions = sessions;
        this.permissionByTopic =
                topics.stream().collect(Collectors.toMap(TopicPermission::destination, TopicPermission::permission));
    }

    ChannelInterceptor inbound() {
        return new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                check(message);
                return message;
            }
        };
    }

    /** Chạy trên luồng gửi tin, không phải luồng của người vừa gây ra sự kiện: luồng đó còn đang kết thúc transaction. */
    ExecutorChannelInterceptor outbound() {
        return new ExecutorChannelInterceptor() {
            @Override
            public Message<?> beforeHandle(Message<?> message, MessageChannel channel, MessageHandler handler) {
                return stillAllowed(message);
            }
        };
    }

    @EventListener
    void onDisconnect(SessionDisconnectEvent event) {
        connections.remove(event.getSessionId());
    }

    private void check(Message<?> message) {
        StompHeaderAccessor frame = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (frame == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (frame.getMessageType() == SimpMessageType.HEARTBEAT) {
            return;
        }
        switch (frame.getCommand()) {
            case CONNECT, STOMP -> connect(frame);
            case SUBSCRIBE -> requireTopic(frame);
            case UNSUBSCRIBE, DISCONNECT -> { }
            case null, default -> throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private void connect(StompHeaderAccessor frame) {
        CurrentUser user = Optional.ofNullable(frame.getFirstNativeHeader(AUTHORIZATION))
                .filter(header -> header.regionMatches(true, 0, BEARER, 0, BEARER.length()))
                .flatMap(header -> sessions.authenticate(header.substring(BEARER.length()).strip()))
                .map(AuthenticatedUser::user)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED));
        if (user.mustChangePassword()) {
            throw new BusinessException(ErrorCode.PASSWORD_CHANGE_REQUIRED);
        }
        connections.put(frame.getSessionId(), user);
        frame.setUser(new Listener(user.userId()));
    }

    private void requireTopic(StompHeaderAccessor frame) {
        CurrentUser user = connections.get(frame.getSessionId());
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        AuthenticatedUser current =
                sessions.recheck(user).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED));
        if (!mayRead(frame.getDestination(), current)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    /** Không còn được nghe thì đổi tin thành khung ERROR: Spring gửi khung đó rồi đóng kết nối. */
    private Message<?> stillAllowed(Message<?> message) {
        if (SimpMessageHeaderAccessor.getMessageType(message.getHeaders()) != SimpMessageType.MESSAGE) {
            return message;
        }
        String sessionId = SimpMessageHeaderAccessor.getSessionId(message.getHeaders());
        String destination = SimpMessageHeaderAccessor.getDestination(message.getHeaders());
        CurrentUser user = sessionId == null ? null : connections.get(sessionId);
        Optional<AuthenticatedUser> current = user == null ? Optional.empty() : sessions.recheck(user);
        if (current.isEmpty()) {
            return errorFrame(ErrorCode.UNAUTHENTICATED.name(), sessionId);
        }
        return mayRead(destination, current.get()) ? message : errorFrame(ErrorCode.FORBIDDEN.name(), sessionId);
    }

    private boolean mayRead(@Nullable String destination, AuthenticatedUser user) {
        String permission = destination == null ? null : permissionByTopic.get(destination);
        return permission != null && !user.user().mustChangePassword() && user.permissions().contains(permission);
    }

    static Message<byte[]> errorFrame(String code, @Nullable String sessionId) {
        StompHeaderAccessor frame = StompHeaderAccessor.create(StompCommand.ERROR);
        frame.setMessage(code);
        frame.setSessionId(sessionId);
        frame.setLeaveMutable(true);
        return MessageBuilder.createMessage(EMPTY, frame.getMessageHeaders());
    }

    /** Tên là id tài khoản, để gửi riêng cho một người. */
    private record Listener(long userId) implements Principal {

        @Override
        public String getName() {
            return Long.toString(userId);
        }
    }
}
