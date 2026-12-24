package com.gym.crm.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TransactionIdFilterTest {

    private final TransactionIdFilter filter = new TransactionIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void generatesUuidSetsHeaderAndClearsMdcAfterRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> mdcInsideChain.set(MDC.get(TransactionIdFilter.MDC_KEY));

        filter.doFilter(request, response, chain);

        String headerValue = response.getHeader(TransactionIdFilter.TRANSACTION_ID_HEADER);
        assertNotNull(headerValue);
        assertDoesNotThrow(() -> UUID.fromString(headerValue));
        assertEquals(headerValue, mdcInsideChain.get());
        assertNull(MDC.get(TransactionIdFilter.MDC_KEY));
    }

    @Test
    void preservesValidClientProvidedTransactionId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/trainees");
        request.addHeader(TransactionIdFilter.TRANSACTION_ID_HEADER, "  upstream-req_123.45  ");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            assertEquals("upstream-req_123.45", MDC.get(TransactionIdFilter.MDC_KEY));
        });

        assertEquals("upstream-req_123.45", response.getHeader(TransactionIdFilter.TRANSACTION_ID_HEADER));
        assertNull(MDC.get(TransactionIdFilter.MDC_KEY));
    }

    @Test
    void replacesUnsafeIncomingTransactionIdWithGeneratedUuid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");
        request.addHeader(TransactionIdFilter.TRANSACTION_ID_HEADER, "bad-id\r\nINJECTED");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {});

        String headerValue = response.getHeader(TransactionIdFilter.TRANSACTION_ID_HEADER);
        assertNotNull(headerValue);
        assertNotEquals("bad-id\r\nINJECTED", headerValue);
        assertDoesNotThrow(() -> UUID.fromString(headerValue));
    }

    @Test
    void clearsMdcEvenWhenFilterChainThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ServletException.class, () ->
                filter.doFilter(request, response, (req, res) -> {
                    assertNotNull(MDC.get(TransactionIdFilter.MDC_KEY));
                    throw new ServletException("boom");
                }));

        assertNull(MDC.get(TransactionIdFilter.MDC_KEY));
    }
}