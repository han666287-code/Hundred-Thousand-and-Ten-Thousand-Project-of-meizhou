package com.yunshangdongshi.common.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ApiResponseTest {
    @Test
    void createsSuccessResponse() {
        ApiResponse<String> response = ApiResponse.success("ok", "request-1");

        assertEquals("SUCCESS", response.code());
        assertEquals("ok", response.data());
        assertEquals("request-1", response.requestId());
    }

    @Test
    void createsFailureResponseWithoutData() {
        ApiResponse<Void> response = ApiResponse.failure("E_1", "failed", "request-2");

        assertEquals("E_1", response.code());
        assertNull(response.data());
    }
}
