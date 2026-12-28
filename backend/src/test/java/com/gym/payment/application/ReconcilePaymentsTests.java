package com.gym.payment.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.payment.FakeVnpay;
import com.gym.payment.FakeVnpay.Reply;
import com.gym.payment.PaymentApi;
import com.gym.payment.PaymentApi.Reconciliation;
import com.gym.payment.PaymentTestSupport;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Không nhận được IPN thì backend tự hỏi VNPay (UC-PAY-01 E1). */
class ReconcilePaymentsTests extends PaymentTestSupport {

    private static final Reconciliation NOTHING = new Reconciliation(0, 0);
    private static final Reconciliation ONE = new Reconciliation(1, 0);

    /** Gói giữ 15 phút, link hết hạn sớm hơn 90 giây. */
    private static final Duration LINK = Duration.ofSeconds(13 * 60 + 30);

    @Autowired
    private PaymentApi payments;

    @Test
    void quaNamPhutMoiHoiVaKichHoatGoi() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        vnpay.transaction(PRICE, "00");

        age(ref, Duration.ofMinutes(4));
        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        assertThat(vnpay.requests).isEmpty();

        age(ref, Duration.ofMinutes(1));
        assertThat(payments.reconcilePending()).isEqualTo(ONE);
        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
        assertThat(vnpay.requests).singleElement().satisfies(request -> assertThat(request)
                .containsEntry("vnp_TxnRef", ref)
                .containsEntry("vnp_TransactionDate", jdbc.queryForObject("""
                        SELECT to_char(gateway_created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYYMMDDHH24MISS')
                        FROM payment""", String.class)));

        assertThat(payments.reconcilePending()).as("đã có kết quả").isEqualTo(NOTHING);
        assertThat(paid(ref)).as("IPN tới sau").isEqualTo("02");
        assertThat(events.all()).hasSize(1);
    }

    /** Link ngắn do gói sắp hết hạn: không chờ đủ 5 phút, để kịp trước khi gói bị hủy. */
    @Test
    void linkHetHanThiHoiNgay() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        clock.set(TODAY + "T09:12:00");
        String ref = checkout(ha, membershipId);
        vnpay.transaction(PRICE, "00");

        age(ref, Duration.ofSeconds(80));
        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        age(ref, Duration.ofSeconds(15));
        assertThat(payments.reconcilePending()).isEqualTo(ONE);
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
    }

    /** Tua giờ demo không làm khách trả tiền nhanh hơn: vẫn chờ theo giờ thật. */
    @Test
    void khongPhuThuocGioGiaLap() throws Exception {
        Person ha = member("ha");
        checkout(ha, pending(ha));
        clock.set(TODAY.plusDays(3) + "T09:00:00");

        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        assertThat(vnpay.requests).isEmpty();
    }

    /** 01 là chưa trả xong, 91 là chưa mở trang: có thể khách đang nhập OTP đúng lúc link hết hạn. */
    @ParameterizedTest
    @CsvSource({"00, 01", "91, 01"})
    void chuaTraThiHoiThemRoiMoiKetLuan(String responseCode, String transactionStatus) throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));
        vnpay.answer(Map.of("vnp_ResponseCode", responseCode, "vnp_TransactionStatus", transactionStatus,
                "vnp_Amount", Long.toString(PRICE * 100)));

        age(ref, Duration.ofSeconds(13 * 60 + 35));
        for (int minute = 0; minute < 3; minute++) {
            assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
            assertThat(paymentStatus(ref)).isEqualTo("PENDING");
            age(ref, Duration.ofMinutes(1));
        }
        assertThat(payments.reconcilePending()).isEqualTo(ONE);

        assertThat(paymentStatus(ref)).isEqualTo("FAILED");
        assertThat(auditActions()).as("VNPay đã trả lời nên không cần người tra").isEmpty();
        assertThat(vnpay.requests).hasSize(4);
        assertThat(vnpay.requests.stream().map(request -> request.get("vnp_RequestId"))).doesNotHaveDuplicates();
        assertThat(paid(ref)).as("tiền về muộn vẫn được ghi nhận").isEqualTo("00");
    }

    /** {@code vnp_ResponseCode = 00} chỉ là hỏi được. */
    @ParameterizedTest
    @CsvSource({"01, PENDING, 0", "02, FAILED, 1", "04, FAILED, 1", "07, FAILED, 1"})
    void hoiDuocMaChuaTraTienThiKhongKichHoat(String transactionStatus, String expected, int settled) throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        age(ref, Duration.ofMinutes(6));
        vnpay.transaction(PRICE, transactionStatus);

        assertThat(payments.reconcilePending()).isEqualTo(new Reconciliation(settled, 0));

        assertThat(paymentStatus(ref)).isEqualTo(expected);
        assertThat(statusOf(membershipId)).isEqualTo("PENDING_PAYMENT");
        assertThat(auditActions()).hasSize(List.of("04", "07").contains(transactionStatus) ? 1 : 0);
    }

    /** Không hỏi được thì chưa biết gì, kể cả khi link đã hết hạn. */
    @ParameterizedTest
    @ValueSource(strings = {"02", "03", "94", "97", "99"})
    void hoiKhongDuocThiGiuNguyen(String responseCode) throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));
        age(ref, Duration.ofMinutes(30));
        vnpay.answer(Map.of("vnp_ResponseCode", responseCode));

        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        assertThat(paymentStatus(ref)).isEqualTo("PENDING");

        age(ref, Duration.ofMinutes(1));
        vnpay.transaction(PRICE, "00");
        assertThat(payments.reconcilePending()).isEqualTo(ONE);
        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
    }

    /** Sandbox trả 99 không chữ ký cho mọi câu hỏi: không để giao dịch chờ mãi, nhưng phải để lại dấu cho Admin tra. */
    @Test
    void linkHetHan60PhutVanKhongHoiDuocThiKetLuanThatBai() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        vnpay.respond(request -> new Reply(200,
                "{\"vnp_ResponseCode\":\"99\",\"vnp_Message\":\"Unexpected error\"}"));

        age(ref, LINK.plusMinutes(59));
        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        assertThat(paymentStatus(ref)).isEqualTo("PENDING");
        assertThat(auditActions()).isEmpty();

        age(ref, Duration.ofMinutes(1));
        assertThat(payments.reconcilePending()).isEqualTo(ONE);
        assertThat(paymentStatus(ref)).isEqualTo("FAILED");
        assertThat(statusOf(membershipId)).as("gói có hạn riêng").isEqualTo("PENDING_PAYMENT");
        assertThat(jdbc.queryForMap("SELECT action, target_id, detail ->> 'transactionRef' AS ref FROM audit_log"))
                .containsEntry("action", "PAYMENT_UNVERIFIED")
                .containsEntry("target_id", paymentOf(ref).get("id"))
                .containsEntry("ref", ref);

        assertThat(payments.reconcilePending()).as("đã kết luận").isEqualTo(NOTHING);
        assertThat(paid(ref)).as("IPN tới muộn").isEqualTo("00");
        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
    }

    /** IPN tới trong lúc hỏi hỏng: lời hỏi hỏng không được đè kết quả đã có. */
    @Test
    void hoiHongKhongDeKetQuaCuaIpn() throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));
        age(ref, LINK.plusMinutes(61));
        vnpay.respond(request -> {
            try {
                assertThat(paid(ref)).isEqualTo("00");
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return new Reply(500, "");
        });

        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
        assertThat(auditActions()).isEmpty();
    }

    @Test
    void saiSoTienThiKhongGhiNhan() throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));
        age(ref, Duration.ofMinutes(6));
        vnpay.transaction(PRICE - 1, "00");

        assertThat(payments.reconcilePending()).isEqualTo(NOTHING);
        assertThat(paymentStatus(ref)).isEqualTo("PENDING");
    }

    @Test
    void goiDaHuyMaVnpayBaoDaTraThiPhaiHoan() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        cancel(ha, membershipId);
        assertThat(paymentStatus(ref)).as("hủy gói chưa kết luận giao dịch").isEqualTo("PENDING");
        age(ref, Duration.ofMinutes(6));
        vnpay.transaction(PRICE, "00");

        assertThat(payments.reconcilePending()).isEqualTo(ONE);
        assertThat(paymentOf(ref)).containsEntry("status", "SUCCESS").containsEntry("refund_required", true);
    }

    @Test
    void loiMotGiaoDichKhongChanGiaoDichKhac() throws Exception {
        Person ha = member("ha");
        Person minh = member("minh");
        long packageId = packageOf(30, PRICE, 0);
        String first = checkout(ha, idOf(register(ha, packageId)));
        String second = checkout(minh, idOf(register(minh, packageId)));
        age(first, Duration.ofMinutes(6));
        age(second, Duration.ofMinutes(6));
        vnpay.transaction(PRICE, "00");
        events.failFor(ha.memberId());

        assertThat(payments.reconcilePending()).isEqualTo(new Reconciliation(1, 1));
        assertThat(paymentStatus(first)).isEqualTo("PENDING");
        assertThat(paymentStatus(second)).isEqualTo("SUCCESS");
    }

    /** IPN tới đúng lúc đang hỏi VNPay: không phải chờ, vì lúc gọi mạng không giữ khóa nào. */
    @Test
    void ipnKhongPhaiChoLucDangHoiVnpay() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        age(ref, Duration.ofMinutes(6));
        vnpay.respond(request -> {
            try {
                assertThat(paid(ref)).isEqualTo("00");
            } catch (Exception e) {
                return new Reply(500, "");
            }
            return FakeVnpay.signed(request,
                    Map.of("vnp_Amount", Long.toString(PRICE * 100), "vnp_TransactionStatus", "00"));
        });

        assertThat(payments.reconcilePending()).as("IPN đã làm xong trước").isEqualTo(NOTHING);
        assertThat(paymentStatus(ref)).isEqualTo("SUCCESS");
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
        assertThat(events.all()).hasSize(1);
    }

    @RepeatedTest(5)
    void ipnVaDoiSoatCungLucChiKichHoatMotLan() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        age(ref, Duration.ofMinutes(6));
        vnpay.transaction(PRICE, "00");

        List<Object> results = together(
                () -> paid(ref), () -> payments.reconcilePending(), () -> poll(ha, ref).andReturn());

        assertThat(results.get(0)).isIn("00", "02");
        assertThat(((Reconciliation) results.get(1)).failed()).isZero();
        assertThat(vnpay.requests).as("tác vụ và ứng dụng không cùng hỏi").hasSizeLessThanOrEqualTo(1);
        assertThat(paymentOf(ref)).containsEntry("status", "SUCCESS").containsEntry("refund_required", false);
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
        assertThat(events.all()).hasSize(1);
    }
}
