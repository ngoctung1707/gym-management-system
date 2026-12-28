package com.gym.config;

import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Chặn việc gọi dịch vụ ngoài khi đang mở transaction: dịch vụ chậm sẽ giữ kết nối và khóa dòng của CSDL. */
public final class ExternalCalls {

    private ExternalCalls() {
    }

    public static void requireNoTransaction(String service) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Không được gọi " + service + " khi đang mở transaction");
        }
    }
}
