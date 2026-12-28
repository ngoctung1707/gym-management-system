package com.gym.payment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.gym.membership.MembershipActivated;
import com.gym.payment.FakeVnpay;
import com.gym.payment.PaymentSucceeded;
import com.gym.payment.PaymentTestSupport;
import com.gym.payment.RefundRequired;
import com.gym.payment.domain.VnpaySignature;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** IPN trên giao dịch thật trong CSDL. */
class IpnSettlementTests extends PaymentTestSupport {

    @Autowired
    private TransactionTemplate transaction;

    /** Bảy ca {@code ipnDecision}: ngoài mã trả về, kiểm tra cả những gì được ghi xuống. */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6})
    void khopCaKiemThu(int index) throws Exception {
        JsonNode sample = JsonMapper.shared()
                .readTree(Path.of("src/test/resources/ca-kiem-thu/07-goi-lich-thanh-toan.json").toFile())
                .get("ipnDecision").get(index);
        JsonNode input = sample.get("dauVao");
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        String before = "PENDING";
        if (!input.get("payment").isNull()) {
            before = input.at("/payment/status").asString();
            assertThat(input.at("/payment/amount").asLong()).isEqualTo(PRICE);
            jdbc.update("UPDATE payment SET status = ? WHERE transaction_ref = ?", before, ref);
            jdbc.update("UPDATE membership SET status = ? WHERE id = ?",
                    input.get("membershipStatus").asString(), membershipId);
        }
        String success = input.get("gatewaySuccess").asBoolean() ? "00" : "24";
        Map<String, String> params = new TreeMap<>(Map.of(
                "vnp_TxnRef", input.get("payment").isNull() ? "KHONG-CO" : ref,
                "vnp_Amount", input.get("vnpAmount").asString(),
                "vnp_ResponseCode", success,
                "vnp_TransactionStatus", success.equals("00") ? "00" : "02"));
        String signature = input.get("signatureValid").asBoolean()
                ? new VnpaySignature(FakeVnpay.SECRET).sign(params) : "0".repeat(128);

        assertThat(sendIpn(params, signature)).isEqualTo(sample.at("/ketQua/rspCode").asString());

        Map<String, Object> payment = paymentOf(ref);
        switch (sample.at("/ketQua/action").asString()) {
            case "NONE" -> {
                assertThat(payment).containsEntry("status", before).containsEntry("refund_required", false);
                assertThat(events.all()).isEmpty();
            }
            case "MARK_FAILED" -> {
                assertThat(payment).containsEntry("status", "FAILED");
                assertThat(statusOf(membershipId)).isEqualTo("PENDING_PAYMENT");
            }
            case "MARK_SUCCESS_AND_ACTIVATE" -> {
                assertThat(payment).containsEntry("status", "SUCCESS").containsEntry("refund_required", false);
                assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
            }
            case "MARK_SUCCESS_REFUND_REQUIRED" -> {
                assertThat(payment).containsEntry("status", "SUCCESS").containsEntry("refund_required", true);
                assertThat(statusOf(membershipId)).isEqualTo("CANCELLED");
            }
            default -> throw new AssertionError("Ca có hành động lạ");
        }
    }

    @Test
    void thanhCongThiGhiDuVaPhatSuKien() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        clock.set(TODAY + "T09:05:00");

        assertThat(paid(ref)).isEqualTo("00");

        Map<String, Object> payment = paymentOf(ref);
        assertThat(payment).containsEntry("gateway_transaction_no", "14226112")
                .as("cùng nguồn giờ với ngày của gói").containsEntry("paid_at", Timestamp.from(clock.instant()));
        assertThat(payment.get("gateway_payload").toString())
                .contains("vnp_BankCode", "NCB").doesNotContain("SecureHash");
        assertThat(paymentEvents.all).containsExactly(
                new PaymentSucceeded(ha.memberId(), (long) payment.get("id"), membershipId, PRICE));
        assertThat(events.all()).hasSize(1).first().isInstanceOf(MembershipActivated.class);
        assertThat(auditActions()).isEmpty();
    }

    /** Hỏi thành công chưa phải là trả tiền thành công: thiếu một trong hai mã {@code 00} thì không kích hoạt. */
    @ParameterizedTest
    @CsvSource({"00, 01, PENDING", "00, 02, FAILED", "24, 00, FAILED", "07, 00, FAILED"})
    void phaiDuCaHaiMa(String responseCode, String transactionStatus, String expected) throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);

        assertThat(ipn(ref, PRICE, responseCode, transactionStatus)).isEqualTo("00");

        assertThat(paymentStatus(ref)).isEqualTo(expected);
        assertThat(statusOf(membershipId)).isEqualTo("PENDING_PAYMENT");
        assertThat(events.all()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"04", "07"})
    void khachCoTheDaBiTruTienThiGhiNhatKy(String transactionStatus) throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);

        ipn(ref, PRICE, "00", transactionStatus);

        assertThat(paymentStatus(ref)).isEqualTo("FAILED");
        assertThat(statusOf(membershipId)).isEqualTo("PENDING_PAYMENT");
        assertThat(auditActions()).containsExactly("PAYMENT_SUSPICIOUS");
        assertThat(jdbc.queryForObject("SELECT detail::text FROM audit_log", String.class))
                .contains(ref, "\"transactionStatus\": \"" + transactionStatus + "\"");
    }

    @Test
    void thatBaiRoiThanhCongMuonVanKichHoat() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);

        assertThat(ipn(ref, PRICE, "24", "02")).isEqualTo("00");
        assertThat(ipn(ref, PRICE, "24", "02")).as("báo thất bại lần hai").isEqualTo("02");
        assertThat(paid(ref)).isEqualTo("00");

        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
    }

    @Test
    void tienVeSauKhiHuyGoiThiPhaiHoan() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        cancel(ha, membershipId);

        assertThat(paid(ref)).isEqualTo("00");
        assertThat(paid(ref)).isEqualTo("02");

        assertThat(paymentOf(ref)).containsEntry("status", "SUCCESS").containsEntry("refund_required", true);
        assertThat(statusOf(membershipId)).isEqualTo("CANCELLED");
        assertThat(paymentEvents.all).containsExactly(
                new RefundRequired(ha.memberId(), (long) paymentOf(ref).get("id"), membershipId, PRICE));
        assertThat(auditActions()).containsExactly("REFUND_REQUIRED");
    }

    /** Lỗi giữa chừng: hoàn tác hết, VNPay gửi lại thì làm được. */
    @Test
    void loiKhiKichHoatThiTra99VaGuiLaiDuoc() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        events.failFor(ha.memberId());

        assertThat(paid(ref)).isEqualTo("99");
        assertThat(paymentStatus(ref)).isEqualTo("PENDING");
        assertThat(statusOf(membershipId)).isEqualTo("PENDING_PAYMENT");

        events.reset();
        assertThat(paid(ref)).isEqualTo("00");
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
    }

    // ---------------------------------------------------------------- Cùng lúc

    @RepeatedTest(5)
    void haiIpnTrungCungLucChiKichHoatMotLan() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);

        assertThat(together(() -> paid(ref), () -> paid(ref))).containsExactlyInAnyOrder("00", "02");

        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
        assertThat(events.all()).hasSize(1);
        assertThat(paymentEvents.all).hasSize(1);
        assertThat(paymentOf(ref)).containsEntry("refund_required", false);
    }

    /** Bấm thanh toán hai lần rồi trả cả hai: một khoản cho gói, khoản kia phải hoàn, không lỗi 99. */
    @Test
    void haiGiaoDichChoMotGoi() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String first = checkout(ha, membershipId);
        String second = checkout(ha, membershipId);

        assertThat(paid(second)).isEqualTo("00");
        assertThat(paid(first)).isEqualTo("00");

        assertThat(paymentOf(second)).containsEntry("status", "SUCCESS").containsEntry("refund_required", false);
        assertThat(paymentOf(first)).containsEntry("status", "SUCCESS").containsEntry("refund_required", true);
        assertThat(events.all()).hasSize(1);
    }

    @RepeatedTest(5)
    void haiGiaoDichChoMotGoiCungLuc() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String first = checkout(ha, membershipId);
        String second = checkout(ha, membershipId);

        assertThat(together(() -> paid(first), () -> paid(second))).containsExactly("00", "00");

        assertThat(List.of(paymentOf(first).get("refund_required"), paymentOf(second).get("refund_required")))
                .containsExactlyInAnyOrder(true, false);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment WHERE status = 'SUCCESS'", Integer.class))
                .isEqualTo(2);
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
        assertThat(events.all()).hasSize(1);
    }

    /** Hủy trước thì tiền phải hoàn, trả trước thì không hủy được; không bao giờ mất dấu khoản tiền. */
    @RepeatedTest(5)
    void ipnVaHuyGoiCungLuc() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);

        List<Object> results = together(
                () -> paid(ref), () -> cancel(ha, membershipId).andReturn().getResponse().getStatus());

        assertThat(results.get(0)).isEqualTo("00");
        boolean cancelled = results.get(1).equals(200);
        assertThat(statusOf(membershipId)).isEqualTo(cancelled ? "CANCELLED" : "ACTIVE");
        assertThat(paymentOf(ref)).containsEntry("status", "SUCCESS").containsEntry("refund_required", cancelled);
    }

    /** Thứ tự khóa ở 01 mục 9: đang chờ {@code member} thì đã giữ {@code payment}, chưa giữ {@code membership}. */
    @Test
    void khoaPaymentRoiMemberRoiMembership() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        ExecutorService other = Executors.newSingleThreadExecutor();
        try {
            Future<String> running = transaction.execute(status -> {
                jdbc.queryForList("SELECT id FROM member WHERE id = ? FOR UPDATE", ha.memberId());
                Future<String> started = other.submit(() -> paid(ref));
                await().atMost(Duration.ofSeconds(10)).until(() -> jdbc.queryForObject("""
                        SELECT count(*) FROM pg_stat_activity
                        WHERE datname = current_database() AND wait_event_type = 'Lock'""", Integer.class) == 1);
                assertThat(jdbc.queryForList("SELECT id FROM payment FOR UPDATE SKIP LOCKED")).isEmpty();
                assertThat(jdbc.queryForList("SELECT id FROM membership FOR UPDATE SKIP LOCKED")).hasSize(1);
                return started;
            });
            assertThat(running.get(10, TimeUnit.SECONDS)).isEqualTo("00");
        } finally {
            other.shutdownNow();
        }
    }
}
