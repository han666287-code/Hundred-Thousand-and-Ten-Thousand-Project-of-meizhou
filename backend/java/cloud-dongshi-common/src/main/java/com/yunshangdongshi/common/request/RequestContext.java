package com.yunshangdongshi.common.request;

import org.slf4j.MDC;

public final class RequestContext {
    public static final String REQUEST_ID = "requestId";

    private RequestContext() {
    }

    public static String currentRequestId() {
        String requestId = MDC.get(REQUEST_ID);
        return requestId == null || requestId.isBlank() ? "unavailable" : requestId;
    }
}
