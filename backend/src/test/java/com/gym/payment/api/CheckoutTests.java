package com.gym.payment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.payment.FakeVnpay;
import com.gym.payment.PaymentTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

/** {@code createPayment}, {@code getMyPayment}, {@code handleVnpayReturn}. */
class CheckoutTests extends PaymentTestSupport {

    // ------------------------------------------------------------ Tạo giao dịch

    /** Hạn link: 15 phút của gói trừ 90 giây, tính từ giờ thật dù {@code Clock} đang ở năm 2030. */
    @Test
    void taoGiaoDichVaLinkHetHanTruocGoi() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);

        String body = pay(ha, membershipId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(PRICE))
                .andReturn().getResponse().getContentAsString();

        String ref = JsonPath.read(body, "$.transactionRef");
        assertThat(ref).matches("GD300304[2-9A-Z]{10}");
        assertThat(JsonPath.<String>read(body, "$.paymentUrl"))
                .startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_Amount=" + PRICE * 100 + "&")
                .contains("&vnp_TxnRef=" + ref + "&");
        assertThat(OffsetDateTime.parse(JsonPath.read(body, "$.expiresAt")).toInstant())
                .isCloseTo(Instant.now().plus(Duration.ofSeconds(13 * 60 + 30)), within(1, ChronoUnit.MINUTES));
        assertThat(paymentOf(ref))
                .containsEntry("status", "PENDING").containsEntry("membership_id", membershipId)
                .containsEntry("method", "VNPAY").containsEntry("amount", PRICE)
                .containsEntry("created_at", Timestamp.from(clock.instant()));
        assertThat(((Timestamp) paymentOf(ref).get("gateway_created_at")).toInstant())
                .isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
    }

    /** Admin đổi giá trong lúc chờ: trả đúng giá lúc đăng ký. */
    @Test
    void traDungGiaLucDangKy() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        jdbc.update("UPDATE membership_package SET price = 9000000 WHERE name = ?", PACKAGE_NAME);

        pay(ha, membershipId).andExpect(jsonPath("$.amount").value(PRICE));
    }

    @ParameterizedTest
    @CsvSource({"09:12:30, 201", "09:12:31, 409", "09:14:59, 409", "09:15:30, 409"})
    void conDuoiHaiPhutRuoiThiKhongTaoNua(String time, int expected) throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        clock.set(TODAY + "T" + time);

        var result = pay(ha, membershipId).andExpect(status().is(expected));

        if (expected == 409) {
            result.andExpect(jsonPath("$.code").value("MEMBERSHIP_NOT_PAYABLE"))
                    .andExpect(jsonPath("$.meta.reason").value("NOT_ENOUGH_TIME"));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM payment", Integer.class)).isZero();
        }
    }

    @Test
    void goiKhongConChoThiTuChoi() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        cancel(ha, membershipId);

        pay(ha, membershipId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_NOT_PAYABLE"))
                .andExpect(jsonPath("$.meta").doesNotExist());
    }

    @Test
    void goiCuaNguoiKhacHoacKhongCoTra404() throws Exception {
        Person ha = member("ha");
        Person minh = member("minh");

        pay(minh, pending(ha)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        pay(minh, 999_999_999L).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment", Integer.class)).isZero();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"method\": \"VNPAY\"} | membershipId",
        "{\"membershipId\": 1} | method",
        "{\"membershipId\": 1, \"method\": \"CASH\"} | method",
        "{\"membershipId\": 1, \"method\": \"VNPAY\", \"promotionCode\": \"NAMMOI\"} | promotionCode"
    })
    void duLieuSaiBaoDungTruong(String body, String field) throws Exception {
        mockMvc.perform(post("/api/me/payments").header("Authorization", member("ha").bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    @Test
    void thieuQuyenHoacChuaDangNhapThiBiChan() throws Exception {
        String admin = admin();
        mockMvc.perform(post("/api/me/payments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me/payments/GD-1")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/me/payments").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/me/payments/GD-1").header("Authorization", admin)).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------- Xem kết quả

    @Test
    void xemGiaoDichDaThanhToanKemGoi() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);
        paid(ref);

        poll(ha, ref)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionRef").value(ref))
                .andExpect(jsonPath("$.method").value("VNPAY"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(PRICE))
                .andExpect(jsonPath("$.originalAmount").value(PRICE))
                .andExpect(jsonPath("$.discountAmount").value(0))
                .andExpect(jsonPath("$.refundRequired").value(false))
                .andExpect(jsonPath("$.paidAt").value("2030-03-04T09:00:00+07:00"))
                .andExpect(jsonPath("$.createdAt").value("2030-03-04T09:00:00+07:00"))
                .andExpect(jsonPath("$.membership.id").value(membershipId))
                .andExpect(jsonPath("$.membership.status").value("ACTIVE"))
                .andExpect(jsonPath("$.membership.package.name").value(PACKAGE_NAME))
                .andExpect(jsonPath("$.membership.endDate").value("2030-04-02"));
        assertThat(vnpay.requests).as("đã có kết quả thì không hỏi VNPay").isEmpty();
    }

    @Test
    void giaoDichCuaNguoiKhacTra404VaKhongHoiVnpay() throws Exception {
        Person ha = member("ha");
        Person minh = member("minh");
        String ref = checkout(ha, pending(ha));
        age(ref, Duration.ofMinutes(2));

        poll(minh, ref).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        poll(ha, "KHONG-CO").andExpect(status().isNotFound());
        assertThat(vnpay.requests).isEmpty();
    }

    /** Ứng dụng hỏi mỗi 3 giây: VNPay chỉ bị hỏi sau 30 giây, và không quá một lần mỗi 30 giây. */
    @Test
    void ungDungHoiLienTucThiVnpayChiBiHoiThua() throws Exception {
        Person ha = member("ha");
        long membershipId = pending(ha);
        String ref = checkout(ha, membershipId);

        poll(ha, ref).andExpect(jsonPath("$.status").value("PENDING"));
        assertThat(vnpay.requests).isEmpty();

        age(ref, Duration.ofSeconds(31));
        vnpay.transaction(PRICE, "01");
        poll(ha, ref).andExpect(jsonPath("$.status").value("PENDING"));
        poll(ha, ref).andExpect(jsonPath("$.status").value("PENDING"));
        assertThat(vnpay.requests).hasSize(1);

        age(ref, Duration.ofSeconds(31));
        vnpay.transaction(PRICE, "00");
        poll(ha, ref)
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.membership.status").value("ACTIVE"));
        assertThat(vnpay.requests).hasSize(2);
        assertThat(statusOf(membershipId)).isEqualTo("ACTIVE");
    }

    @Test
    void vnpayLoiThiVanTraTrangThaiDangCo() throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));
        age(ref, Duration.ofMinutes(2));
        vnpay.respond(request -> new FakeVnpay.Reply(500, ""));

        poll(ha, ref).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
    }

    // ------------------------------------------------------- Quay về từ VNPay

    /** Không mang kết quả trong URL sang trang sau, vì ai cũng sửa được. */
    @Test
    void quayVeChiMangMaGiaoDich() throws Exception {
        Person ha = member("ha");
        String ref = checkout(ha, pending(ha));

        mockMvc.perform(get("/api/payments/vnpay/return")
                        .param("vnp_TxnRef", ref).param("vnp_ResponseCode", "00").param("vnp_TransactionStatus", "00"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/payment/return?ref=" + ref));
        assertThat(paymentStatus(ref)).isEqualTo("PENDING");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a b", "//xau.example", "GD1&x=1", "GD1\r\nSet-Cookie: a=b"})
    void maSaiDangThiBo(String ref) throws Exception {
        mockMvc.perform(get("/api/payments/vnpay/return").param("vnp_TxnRef", ref))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/payment/return"));
        mockMvc.perform(get("/api/payments/vnpay/return"))
                .andExpect(header().string("Location", "/payment/return"));
    }
}
