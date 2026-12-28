package com.gym.payment;

import com.gym.payment.domain.VnpaySignature;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Đóng vai API {@code querydr} của VNPay qua HTTP thật trên cổng ngẫu nhiên. */
public final class FakeVnpay {

    public static final String SECRET = "KHOA-GIA-CHI-DE-KIEM-THU";
    public static final String TMN_CODE = "DEMOTMN1";

    /** Chép từ tài liệu của VNPay, không dùng lại hằng của mã đang kiểm. */
    private static final List<String> SIGNED = List.of(
            "vnp_ResponseId", "vnp_Command", "vnp_ResponseCode", "vnp_Message", "vnp_TmnCode", "vnp_TxnRef",
            "vnp_Amount", "vnp_BankCode", "vnp_PayDate", "vnp_TransactionNo", "vnp_TransactionType",
            "vnp_TransactionStatus", "vnp_OrderInfo", "vnp_PromotionCode", "vnp_PromotionAmount");

    public final List<Map<String, String>> requests = new CopyOnWriteArrayList<>();

    private final HttpServer server;
    private volatile Function<Map<String, String>, Reply> responder;

    public FakeVnpay() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.setExecutor(Executors.newCachedThreadPool(task -> {
            Thread thread = new Thread(task, "vnpay-gia");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/", exchange -> {
            try (exchange) {
                Map<String, String> request = fields(exchange.getRequestBody().readAllBytes());
                requests.add(request);
                Reply reply = responder.apply(request);
                byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(reply.status(), body.length == 0 ? -1 : body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        reset();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/api/transaction";
    }

    public void stop() {
        server.stop(0);
    }

    /** Không có giao dịch nào. */
    public void reset() {
        requests.clear();
        answer(Map.of("vnp_ResponseCode", "91"));
    }

    /** Trả lời có ký đúng; phần không nêu lấy theo yêu cầu và một giao dịch bình thường. */
    public void answer(Map<String, String> changes) {
        respond(request -> signed(request, changes));
    }

    public void transaction(long amount, String transactionStatus) {
        answer(Map.of("vnp_Amount", Long.toString(amount * 100), "vnp_TransactionStatus", transactionStatus));
    }

    public void respond(Function<Map<String, String>, Reply> responder) {
        this.responder = responder;
    }

    public static Reply signed(Map<String, String> request, Map<String, String> changes) {
        Map<String, String> reply = new HashMap<>(Map.of(
                "vnp_ResponseId", "a1b2c3",
                "vnp_Command", "querydr",
                "vnp_ResponseCode", "00",
                "vnp_Message", "Giao dịch: thành công",
                "vnp_TmnCode", TMN_CODE,
                "vnp_TxnRef", request.get("vnp_TxnRef"),
                "vnp_Amount", "100",
                "vnp_BankCode", "NCB",
                "vnp_TransactionNo", "14226112",
                "vnp_TransactionType", "01"));
        reply.putAll(Map.of("vnp_TransactionStatus", "01", "vnp_OrderInfo", "Thanh toan"));
        reply.putAll(changes);
        reply.put("vnp_SecureHash", new VnpaySignature(SECRET).signFields(reply, SIGNED));
        return new Reply(200, JsonMapper.shared().writeValueAsString(reply));
    }

    private static Map<String, String> fields(byte[] body) {
        Map<String, String> fields = new HashMap<>();
        for (Map.Entry<String, JsonNode> field : JsonMapper.shared().readTree(body).properties()) {
            fields.put(field.getKey(), field.getValue().asString());
        }
        return fields;
    }

    public record Reply(int status, String body) {
    }
}
