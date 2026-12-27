package com.lifetrack.gms.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void preservesSafeRequestIdAndClearsMdcAfterRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/example");
        MockHttpServletResponse response = new MockHttpServletResponse();
        request.addHeader(RequestIdFilter.HEADER_NAME, "front-end.123_A");

        filter.doFilterInternal(request, response, (req, res) ->
                assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isEqualTo("front-end.123_A"));

        assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).isEqualTo("front-end.123_A");
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void replacesMalformedRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/example");
        MockHttpServletResponse response = new MockHttpServletResponse();
        request.addHeader(RequestIdFilter.HEADER_NAME, "bad\nid");

        filter.doFilterInternal(request, response, (req, res) -> {
            String requestId = MDC.get(RequestIdFilter.MDC_KEY);
            assertThat(requestId).matches("[0-9a-f-]{36}");
        });

        assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).matches("[0-9a-f-]{36}");
    }
}
