package com.yunshangdongshi.system.application;

public class SubscriptionDeliveryException extends RuntimeException {
    private final boolean retryable;
    private final String errorCode;

    public SubscriptionDeliveryException(
            boolean retryable,
            String errorCode,
            String message
    ) {
        super(message);
        this.retryable = retryable;
        this.errorCode = errorCode;
    }

    public boolean retryable() {
        return retryable;
    }

    public String errorCode() {
        return errorCode;
    }
}
