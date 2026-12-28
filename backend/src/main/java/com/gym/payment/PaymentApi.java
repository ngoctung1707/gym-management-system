package com.gym.payment;

/** Phần của module {@code payment} cho module khác gọi. */
public interface PaymentApi {

    /**
     * Hỏi VNPay về mọi giao dịch chưa có kết quả đã quá 5 phút hoặc đã hết hạn link. Gọi mạng nên không được gọi khi đang
     * mở transaction. VNPay không trả lời được thì giữ nguyên, lần sau hỏi lại; lỗi ở một giao dịch không chặn giao dịch
     * khác.
     */
    Reconciliation reconcilePending();

    /**
     * @param settled số giao dịch vừa có kết quả
     * @param failed số giao dịch gặp lỗi ngoài dự kiến, không tính trường hợp VNPay không trả lời được
     */
    record Reconciliation(int settled, int failed) {
    }
}
