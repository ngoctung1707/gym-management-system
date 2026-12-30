package com.gym.profile;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Face Service giả, gọi qua HTTP thật theo hợp đồng ở 01 mục 7. "Ảnh" là một dòng chữ nói ai đang ở trong hình; mỗi
 * người có một vector riêng vuông góc với mọi người khác.
 */
public final class FakeFaceService {

    /** Có trong mọi ảnh, để tìm xem ảnh có lọt ra log hay đĩa không. */
    public static final String MARKER = "ANH-KHUON-MAT-THU-NGHIEM";

    private static final int DIMENSIONS = 512;
    private static final String MODEL = "mo-hinh-thu";
    private static final FakeFaceService INSTANCE = new FakeFaceService();

    private final Map<String, Integer> axes = new ConcurrentHashMap<>();
    private final String url;

    private volatile boolean down;
    private volatile String modelName;
    private volatile Runnable duringRequest;

    private FakeFaceService() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.setExecutor(Executors.newCachedThreadPool(task -> {
                Thread thread = new Thread(task, "face-service-gia");
                thread.setDaemon(true);
                return thread;
            }));
            server.createContext("/health", exchange -> reply(exchange, Map.of("status", "UP", "modelName", modelName)));
            server.createContext("/embed", exchange -> {
                Map<String, Object> result = new LinkedHashMap<>(analyze(body(exchange).get("image")));
                result.put("modelName", modelName);
                reply(exchange, result);
            });
            server.createContext("/enroll-check", exchange -> {
                List<Map<String, Object>> images = new ArrayList<>();
                body(exchange).get("images").forEach(image -> images.add(analyze(image)));
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("images", images);
                result.put("minSimilarity", minSimilarity(images));
                result.put("modelName", modelName);
                reply(exchange, result);
            });
            server.start();
            url = "http://127.0.0.1:" + server.getAddress().getPort();
            reset();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static FakeFaceService get() {
        return INSTANCE;
    }

    public String url() {
        return url;
    }

    public void reset() {
        down = false;
        modelName = MODEL;
        duringRequest = () -> { };
    }

    /** Mọi yêu cầu trả lỗi 500. */
    public void goDown() {
        down = true;
    }

    public void useModel(String name) {
        modelName = name;
    }

    /** Chạy khi đã nhận ảnh, trước khi trả lời. */
    public void duringRequest(Runnable action) {
        duringRequest = action;
    }

    public static byte[] face(String person) {
        return face(person, 1);
    }

    /** Khung hình của {@code person} có độ tương đồng đúng bằng {@code similarity} so với ảnh chuẩn. */
    public static byte[] face(String person, double similarity) {
        return image("OK " + person + " " + similarity + " 0.9 null");
    }

    public static byte[] blurry(String person) {
        return image("OK " + person + " 1 0.1 null");
    }

    public static byte[] suspicious(String person) {
        return image("OK " + person + " 1 0.9 0.8");
    }

    public static byte[] noFace() {
        return image("NO_FACE");
    }

    public static byte[] twoFaces() {
        return image("MULTIPLE_FACES");
    }

    public static byte[] notAnImage() {
        return image("IMAGE_INVALID");
    }

    private static byte[] image(String content) {
        return (content + " " + MARKER).getBytes(StandardCharsets.UTF_8);
    }

    private JsonNode body(HttpExchange exchange) throws IOException {
        JsonNode body = JsonMapper.shared().readTree(exchange.getRequestBody().readAllBytes());
        duringRequest.run();
        return body;
    }

    private Map<String, Object> analyze(JsonNode image) {
        String[] parts =
                new String(Base64.getDecoder().decode(image.stringValue()), StandardCharsets.UTF_8).split(" ", 6);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", parts[0]);
        result.put("faceCount", switch (parts[0]) {
            case "OK" -> 1;
            case "MULTIPLE_FACES" -> 2;
            default -> 0;
        });
        if (parts[0].equals("OK")) {
            double quality = Double.parseDouble(parts[3]);
            result.put("embedding", vector(parts[1], Double.parseDouble(parts[2])));
            result.put("quality", quality);
            result.put("lowQuality", quality < 0.5);
            result.put("spoofScore", parts[4].equals("null") ? null : Double.valueOf(parts[4]));
        }
        return result;
    }

    private double[] vector(String person, double similarity) {
        int axis = axes.computeIfAbsent(person, name -> axes.size());
        double[] vector = new double[DIMENSIONS];
        vector[axis] = similarity;
        vector[DIMENSIONS / 2 + axis] = Math.sqrt(1 - similarity * similarity);
        return vector;
    }

    private static Double minSimilarity(List<Map<String, Object>> images) {
        if (images.stream().anyMatch(image -> image.get("embedding") == null)) {
            return null;
        }
        double min = 1;
        for (Map<String, Object> first : images) {
            for (Map<String, Object> second : images) {
                double product = 0;
                for (int i = 0; i < DIMENSIONS; i++) {
                    product += ((double[]) first.get("embedding"))[i] * ((double[]) second.get("embedding"))[i];
                }
                min = Math.min(min, product);
            }
        }
        return min;
    }

    private void reply(HttpExchange exchange, Map<String, Object> body) throws IOException {
        byte[] content = JsonMapper.shared().writeValueAsBytes(body);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(down ? 500 : 200, content.length);
        exchange.getResponseBody().write(content);
        exchange.close();
    }
}
