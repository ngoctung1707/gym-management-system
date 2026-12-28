package com.gym.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("algorithm")
class VnpaySignatureTests {

    private static final Map<String, String> PARAMS = Map.of(
            "vnp_Amount", "1000000", "vnp_TxnRef", "GD-1", "vnp_OrderInfo", "Goi 3 thang");

    private final VnpaySignature signature = new VnpaySignature("KHOA-GIA");

    @Test
    void khopCaKiemThu() {
        JsonNode cases = JsonMapper.shared()
                .readTree(Path.of("src/test/resources/ca-kiem-thu/07-goi-lich-thanh-toan.json").toFile())
                .get("vnpaySign");
        assertThat(cases.size()).isEqualTo(1);
        for (JsonNode sample : cases) {
            Map<String, String> params = new LinkedHashMap<>();
            sample.at("/dauVao/params").properties()
                    .forEach(field -> params.put(field.getKey(), field.getValue().asString()));

            assertThat(VnpaySignature.hashData(params)).isEqualTo(sample.at("/ketQua/hashData").asString());
            assertThat(new VnpaySignature(sample.at("/dauVao/secret").asString()).sign(params))
                    .isEqualTo(sample.at("/ketQua/secureHash").asString());
        }
    }

    @Test
    void boThamSoRongVaHaiThamSoChuKy() {
        Map<String, String> params = new HashMap<>(PARAMS);
        params.put("vnp_BankCode", "");
        params.put("vnp_BankTranNo", null);
        params.put("vnp_SecureHash", "abc");
        params.put("vnp_SecureHashType", "HMACSHA512");

        assertThat(VnpaySignature.hashData(params)).isEqualTo(VnpaySignature.hashData(PARAMS))
                .isEqualTo("vnp_Amount=1000000&vnp_OrderInfo=Goi+3+thang&vnp_TxnRef=GD-1");
    }

    @Test
    void nhanChuKyDungKhongPhanBietHoaThuong() {
        String signed = signature.sign(PARAMS);

        assertThat(signature.matches(PARAMS, signed)).isTrue();
        assertThat(signature.matches(PARAMS, signed.toUpperCase())).isTrue();
    }

    @Test
    void doiMotThamSoHoacDoiKhoaThiSaiChuKy() {
        String signed = signature.sign(PARAMS);
        Map<String, String> changed = new HashMap<>(PARAMS);
        changed.put("vnp_Amount", "100");
        Map<String, String> added = new HashMap<>(PARAMS);
        added.put("vnp_ResponseCode", "00");

        assertThat(signature.matches(changed, signed)).isFalse();
        assertThat(signature.matches(added, signed)).isFalse();
        assertThat(new VnpaySignature("KHOA-KHAC").matches(PARAMS, signed)).isFalse();
    }

    @Test
    void thieuHoacHongChuKy() {
        assertThat(signature.matches(PARAMS, null)).isFalse();
        assertThat(signature.matches(PARAMS, "")).isFalse();
        assertThat(signature.matches(PARAMS, "không phải hex")).isFalse();
        assertThat(signature.matches(PARAMS, signature.sign(PARAMS).substring(2))).isFalse();
    }
}
