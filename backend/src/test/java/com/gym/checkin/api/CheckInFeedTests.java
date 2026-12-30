package com.gym.checkin.api;

import static com.gym.profile.FakeFaceService.face;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.CheckInRejected;
import com.gym.checkin.FaceTestSupport;
import com.gym.checkin.RejectionReason;
import com.gym.identity.TopicPermission;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.support.AbstractSubscribableChannel;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Tin đẩy lên {@code /topic/admin/check-ins}. Phần kết nối và quyền nghe đã kiểm ở {@code WebSocketTests}. */
class CheckInFeedTests extends FaceTestSupport {

    private final List<JsonNode> sent = new CopyOnWriteArrayList<>();
    private final ChannelInterceptor recorder = new ChannelInterceptor() {
        @Override
        public Message<?> preSend(Message<?> message, MessageChannel channel) {
            if ("/topic/admin/check-ins".equals(SimpMessageHeaderAccessor.getDestination(message.getHeaders()))) {
                sent.add(JsonMapper.shared().readTree(new String((byte[]) message.getPayload(), StandardCharsets.UTF_8)));
            }
            return message;
        }
    };

    @Autowired
    @Qualifier("brokerChannel")
    private AbstractSubscribableChannel brokerChannel;

    @Autowired
    private ApplicationEventPublisher publisher;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private List<TopicPermission> topics;

    @BeforeEach
    void listen() {
        kiosk();
        brokerChannel.addInterceptor(recorder);
    }

    @AfterEach
    void stopListening() {
        brokerChannel.removeInterceptor(recorder);
    }

    /** Màn hình trộn tin trực tiếp với danh sách nên hai bên phải cùng một dạng. */
    @Test
    void tinGiongHetDongTrongDanhSach() throws Exception {
        activeMembership(enrolled("an"), 10);
        String admin = admin();

        scan(face("an"));
        clock.set(TODAY + "T09:01:00");
        scan(face("la"));

        JsonNode items = JsonMapper.shared().readTree(mockMvc.perform(
                        get("/api/admin/check-ins").header("Authorization", admin))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).get("items");
        assertThat(sent).containsExactly(items.get(1), items.get(0));
        assertThat(sent.getFirst().get("member").get("fullName").stringValue()).isEqualTo("Người thử");
        assertThat(sent.getLast().get("reasonCode").stringValue()).isEqualTo("NOT_RECOGNIZED");
    }

    @Test
    void quetLapKhongGuiTin() throws Exception {
        activeMembership(enrolled("an"), 10);

        scan(face("an"));
        scan(face("an"));

        assertThat(sent).hasSize(1);
    }

    @Test
    void transactionBiHuyThiKhongGuiTin() {
        transaction.executeWithoutResult(status -> {
            publisher.publishEvent(new CheckInRejected(
                    null, CheckInMethod.FACE, RejectionReason.NOT_RECOGNIZED, clock.instant(), KIOSK_NAME));
            status.setRollbackOnly();
        });

        assertThat(sent).isEmpty();
    }

    @Test
    void kenhDoiQuyenXemNhatKy() {
        assertThat(topics).contains(new TopicPermission("/topic/admin/check-ins", "checkin:read:any"));
    }
}
