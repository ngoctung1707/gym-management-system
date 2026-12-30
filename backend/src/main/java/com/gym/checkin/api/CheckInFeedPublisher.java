package com.gym.checkin.api;

import com.gym.checkin.CheckInRecorded;
import com.gym.checkin.CheckInRejected;
import com.gym.identity.TopicPermission;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Báo cho màn Check-in trực tiếp. Chỉ gửi sau khi đã commit: lượt bị hủy thì Admin không được thấy. */
@Component
class CheckInFeedPublisher {

    static final String TOPIC = "/topic/admin/check-ins";

    private final SimpMessagingTemplate messages;

    CheckInFeedPublisher(SimpMessagingTemplate messages) {
        this.messages = messages;
    }

    @TransactionalEventListener
    void on(CheckInRecorded event) {
        messages.convertAndSend(TOPIC, CheckInFeedItem.of(event));
    }

    @TransactionalEventListener
    void on(CheckInRejected event) {
        messages.convertAndSend(TOPIC, CheckInFeedItem.of(event));
    }

    @Configuration(proxyBeanMethods = false)
    static class Topics {

        @Bean
        TopicPermission checkInTopic() {
            return new TopicPermission(TOPIC, AdminCheckInController.READ_ANY);
        }
    }
}
