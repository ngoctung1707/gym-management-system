package com.gym.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.membership.MembershipTestSupport;
import com.gym.payment.domain.VnpaySignature;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.ResultActions;

/** Phần chung của kiểm thử thanh toán. {@code Clock} đứng ở 04/03/2030, còn giờ gửi VNPay là giờ thật. */
@Import(PaymentTestSupport.Configuration.class)
public abstract class PaymentTestSupport extends MembershipTestSupport {

    protected static final FakeVnpay vnpay = new FakeVnpay();

    protected static final long PRICE = 1_500_000;

    @Autowired
    protected PaymentEvents paymentEvents;

    @DynamicPropertySource
    static void useFakeVnpay(DynamicPropertyRegistry registry) {
        registry.add("gym.vnpay.query-url", vnpay::url);
    }

    @BeforeEach
    void resetPayments() {
        jdbc.update("DELETE FROM audit_log");
        vnpay.reset();
        paymentEvents.all.clear();
    }

    @AfterEach
    void cleanPayments() {
        jdbc.update("DELETE FROM payment");
        jdbc.update("DELETE FROM audit_log");
    }

    /** Đăng ký một gói 30 ngày, trả về id gói đang chờ. */
    protected long pending(Person person) throws Exception {
        return idOf(register(person, packageOf(30, PRICE, 0)).andExpect(status().isCreated()));
    }

    protected ResultActions pay(Person person, long membershipId) throws Exception {
        return mockMvc.perform(post("/api/me/payments").header("Authorization", person.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(TestAccounts.json(Map.of("membershipId", membershipId, "method", "VNPAY"))));
    }

    /** Tạo giao dịch, trả về mã. */
    protected String checkout(Person person, long membershipId) throws Exception {
        String body = pay(person, membershipId).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.transactionRef");
    }

    protected ResultActions poll(Person person, String transactionRef) throws Exception {
        return mockMvc.perform(
                get("/api/me/payments/{ref}", transactionRef).header("Authorization", person.bearer()));
    }

    /** IPN ký đúng, trả về {@code RspCode}. Không có dấu cách vì MockMvc không đổi {@code +} như Tomcat. */
    protected String ipn(String transactionRef, long amount, String responseCode, String transactionStatus)
            throws Exception {
        Map<String, String> params = new TreeMap<>(Map.of(
                "vnp_TmnCode", FakeVnpay.TMN_CODE,
                "vnp_Amount", Long.toString(amount * 100),
                "vnp_BankCode", "NCB",
                "vnp_OrderInfo", "ThanhToan",
                "vnp_TransactionNo", "14226112",
                "vnp_ResponseCode", responseCode,
                "vnp_TransactionStatus", transactionStatus,
                "vnp_TxnRef", transactionRef));
        return sendIpn(params, new VnpaySignature(FakeVnpay.SECRET).sign(params));
    }

    protected String sendIpn(Map<String, String> params, String signature) throws Exception {
        String body = mockMvc.perform(get(URI.create("/api/payments/vnpay/ipn?" + VnpaySignature.hashData(params)
                        + "&vnp_SecureHash=" + signature)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.RspCode");
    }

    protected String paid(String transactionRef) throws Exception {
        return ipn(transactionRef, PRICE, "00", "00");
    }

    /** Coi như giao dịch đã được tạo sớm hơn chừng này, theo giờ thật. */
    protected void age(String transactionRef, Duration duration) {
        String seconds = duration.toSeconds() + " seconds";
        jdbc.update("""
                UPDATE payment SET gateway_created_at = gateway_created_at - ?::interval,
                                   gateway_checked_at = gateway_checked_at - ?::interval,
                                   expires_at = expires_at - ?::interval
                WHERE transaction_ref = ?""", seconds, seconds, seconds, transactionRef);
    }

    protected Map<String, Object> paymentOf(String transactionRef) {
        return jdbc.queryForMap("SELECT * FROM payment WHERE transaction_ref = ?", transactionRef);
    }

    protected String paymentStatus(String transactionRef) {
        return (String) paymentOf(transactionRef).get("status");
    }

    protected List<String> auditActions() {
        return jdbc.queryForList("SELECT action FROM audit_log ORDER BY id", String.class);
    }

    public static class PaymentEvents {

        public final List<Object> all = new CopyOnWriteArrayList<>();

        @EventListener
        void on(PaymentSucceeded event) {
            all.add(event);
        }

        @EventListener
        void on(RefundRequired event) {
            all.add(event);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuration {

        @Bean
        PaymentEvents paymentEvents() {
            return new PaymentEvents();
        }
    }
}
