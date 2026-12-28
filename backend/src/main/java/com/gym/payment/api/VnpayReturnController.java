package com.gym.payment.api;

import com.gym.config.EndpointPermission;
import com.gym.payment.domain.TransactionRef;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trình duyệt của khách quay về từ VNPay. Ai cũng sửa được địa chỉ này nên không tin kết quả trong đó, chỉ mang mã giao
 * dịch sang trang mở lại ứng dụng; ứng dụng tự hỏi kết quả.
 */
@RestController
class VnpayReturnController {

    private static final String PAGE = "/payment/return";

    @GetMapping("/api/payments/vnpay/return")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<Void> handleVnpayReturn(@RequestParam(name = "vnp_TxnRef", required = false) String transactionRef) {
        // Đường dẫn tương đối: trang này nằm ở web, cùng tên miền với tunnel.
        String target = TransactionRef.isWellFormed(transactionRef) ? PAGE + "?ref=" + transactionRef : PAGE;
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).build();
    }
}
