package com.gym.payment.application;

import com.gym.payment.domain.VnpayGateway;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Nhận kết quả thanh toán do VNPay gọi vào. Chưa có giao dịch nào để tra nên chữ ký đúng cũng trả 01 (T1-03). */
@Service
public class VnpayIpnService {

    private static final Logger log = LoggerFactory.getLogger(VnpayIpnService.class);

    private final VnpayGateway gateway;

    VnpayIpnService(VnpayGateway gateway) {
        this.gateway = gateway;
    }

    /** Không ném lỗi: lỗi nào cũng thành {@link IpnResult#ERROR} để VNPay gửi lại. */
    public IpnResult receive(Map<String, List<String>> query) {
        try {
            Map<String, String> params = new HashMap<>();
            for (Map.Entry<String, List<String>> param : query.entrySet()) {
                if (!param.getKey().startsWith("vnp_")) {
                    continue;
                }
                if (param.getValue().size() != 1) {
                    return invalidSignature();
                }
                params.put(param.getKey(), param.getValue().getFirst());
            }
            if (!gateway.isAuthentic(params)) {
                return invalidSignature();
            }
            log.info("IPN VNPay đúng chữ ký: giao dịch {}, vnp_ResponseCode {}, vnp_TransactionStatus {}",
                    params.get("vnp_TxnRef"), params.get("vnp_ResponseCode"), params.get("vnp_TransactionStatus"));
            return IpnResult.ORDER_NOT_FOUND;
        } catch (RuntimeException e) {
            log.error("Không xử lý được IPN VNPay", e);
            return IpnResult.ERROR;
        }
    }

    /** Ai cũng gọi được endpoint này nên không ghi dữ liệu gửi kèm. */
    private static IpnResult invalidSignature() {
        log.warn("IPN VNPay sai chữ ký");
        return IpnResult.INVALID_SIGNATURE;
    }
}
