package com.gym.identity.api;

import com.gym.config.BusinessException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.lang.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

/** STOMP tại {@code /ws}, chỉ để nhận. Quy tắc bảo vệ nằm ở {@link StompAuthorization}. */
@Configuration(proxyBeanMethods = false)
@EnableWebSocketMessageBroker
class WebSocketConfiguration implements WebSocketMessageBrokerConfigurer {

    private static final int MAX_FRAME_BYTES = 8 * 1024;
    private static final int FIRST_FRAME_WITHIN_MILLIS = 10_000;

    /** Tính bằng mili giây, máy chủ gửi và chờ nhận. */
    private static final long[] HEARTBEAT = {10_000, 10_000};

    private final StompAuthorization authorization;
    private final TaskScheduler heartbeats;

    /** {@code @Lazy}: Spring tạo bộ lập lịch này từ chính cấu hình đang được dựng. */
    WebSocketConfiguration(
            StompAuthorization authorization,
            @Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler heartbeats) {
        this.authorization = authorization;
        this.heartbeats = heartbeats;
    }

    /**
     * Nhận mọi {@code Origin}: Next.js chuyển tiếp với {@code Host} khác tên miền của trang nên phép so cùng nguồn luôn
     * sai. Trang lạ mở được kết nối nhưng không làm gì được, vì xác thực bằng token trong khung CONNECT, không bằng cookie.
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
        registry.setErrorHandler(new ErrorCodeOnly());
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic").setHeartbeatValue(HEARTBEAT).setTaskScheduler(heartbeats);
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        registration.setMessageSizeLimit(MAX_FRAME_BYTES);
        // Kết nối chưa xác thực không được treo mãi.
        registration.setTimeToFirstMessage(FIRST_FRAME_WITHIN_MILLIS);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authorization.inbound());
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        registration.interceptors(authorization.outbound());
    }

    /** Khung ERROR chỉ chứa mã lỗi, không chứa thông điệp ngoại lệ. */
    private static final class ErrorCodeOnly extends StompSubProtocolErrorHandler {

        @Override
        public Message<byte[]> handleClientMessageProcessingError(
                @Nullable Message<byte[]> clientMessage, Throwable error) {
            Throwable cause = error;
            while (cause != null && !(cause instanceof BusinessException)) {
                cause = cause.getCause();
            }
            return StompAuthorization.errorFrame(
                    cause instanceof BusinessException known ? known.code().name() : "INTERNAL_ERROR", null);
        }
    }
}
