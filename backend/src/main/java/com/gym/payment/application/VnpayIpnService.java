package com.gym.payment.application;

import com.gym.payment.domain.GatewayOutcome;
import com.gym.payment.domain.GatewayReport;
import com.gym.payment.domain.IpnDecision;
import com.gym.payment.domain.VnpayGateway;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Nhận kết quả thanh toán do VNPay gọi vào. */
@Service
public class VnpayIpnService {

    private static final Logger log = LoggerFactory.getLogger(VnpayIpnService.class);

    private final VnpayGateway gateway;
    private final PaymentSettlement settlement;

    VnpayIpnService(VnpayGateway gateway, PaymentSettlement settlement) {
        this.gateway = gateway;
        this.settlement = settlement;
    }

    /** Không ném lỗi: lỗi nào cũng thành {@link IpnDecision#ERROR} để VNPay gửi lại. */
    public IpnDecision receive(Map<String, List<String>> query) {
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
            GatewayOutcome outcome =
                    GatewayOutcome.of(params.get("vnp_ResponseCode"), params.get("vnp_TransactionStatus"));
            IpnDecision decision = settlement.settle(GatewayReport.of(params, outcome));
            log.info("IPN VNPay đúng chữ ký: giao dịch {}, vnp_ResponseCode {}, vnp_TransactionStatus {}: {}",
                    params.get("vnp_TxnRef"), params.get("vnp_ResponseCode"), params.get("vnp_TransactionStatus"),
                    decision);
            return decision;
        } catch (RuntimeException e) {
            log.error("Không xử lý được IPN VNPay", e);
            return IpnDecision.ERROR;
        }
    }

    /** Ai cũng gọi được endpoint này nên không ghi dữ liệu gửi kèm. */
    private static IpnDecision invalidSignature() {
        log.warn("IPN VNPay sai chữ ký");
        return IpnDecision.INVALID_SIGNATURE;
    }
}
