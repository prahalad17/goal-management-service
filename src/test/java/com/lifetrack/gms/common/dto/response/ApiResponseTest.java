package com.lifetrack.gms.common.dto.response;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void includesCurrentRequestIdInErrorEnvelope() {
        MDC.put("requestId", "request-123");

        ApiResponse<Void> response = new ApiResponse<>(false, "Invalid input");

        assertThat(response.getRequestId()).isEqualTo("request-123");
    }
}
