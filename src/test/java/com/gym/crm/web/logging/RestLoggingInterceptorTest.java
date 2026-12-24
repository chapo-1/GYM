package com.gym.crm.web.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RestLoggingInterceptorTest {

    private final RestLoggingInterceptor interceptor = new RestLoggingInterceptor();

    private Logger logger;
    private Level originalLevel;
    private ListAppender<ILoggingEvent> listAppender;

    @BeforeEach
    void setUp() {
        logger = (Logger) LoggerFactory.getLogger(RestLoggingInterceptor.class);
        originalLevel = logger.getLevel();
        logger.setLevel(Level.INFO);

        listAppender = new ListAppender<>();
        listAppender.start();
        logger.addAppender(listAppender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(listAppender);
        listAppender.stop();
        logger.setLevel(originalLevel);
    }

    @Test
    void masksSensitiveQueryParamsAndLogsSuccessAtInfo() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/trainees/John.Doe/trainings");
        request.setQueryString("trainerName=Alex&password=secretValue&token=abc123&apiSecret=topSecret&flag");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        interceptor.afterCompletion(request, response, new Object(), null);

        List<ILoggingEvent> events = listAppender.list;
        assertEquals(2, events.size());

        ILoggingEvent requestEvent = events.get(0);
        assertEquals(Level.INFO, requestEvent.getLevel());
        String requestMsg = requestEvent.getFormattedMessage();
        assertTrue(requestMsg.contains("GET /api/v1/trainees/John.Doe/trainings?"));
        assertTrue(requestMsg.contains("trainerName=Alex"));
        assertTrue(requestMsg.contains("password=[PROTECTED]"));
        assertTrue(requestMsg.contains("token=[PROTECTED]"));
        assertTrue(requestMsg.contains("apiSecret=[PROTECTED]"));
        assertTrue(requestMsg.contains("flag"));
        assertFalse(requestMsg.contains("secretValue"));
        assertFalse(requestMsg.contains("abc123"));
        assertFalse(requestMsg.contains("topSecret"));

        ILoggingEvent responseEvent = events.get(1);
        assertEquals(Level.INFO, responseEvent.getLevel());
        String responseMsg = responseEvent.getFormattedMessage();
        assertTrue(responseMsg.contains("status=200"));
        assertTrue(responseMsg.contains("message='OK'"));
        assertFalse(responseMsg.contains("durationMs=-1"));
    }

    @Test
    void logs4xxResponsesAtWarnWithHandledErrorMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/trainees");
        request.setAttribute(RestLoggingInterceptor.ERROR_MESSAGE_ATTRIBUTE, "Request validation failed");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(400);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        interceptor.afterCompletion(request, response, new Object(), null);

        List<ILoggingEvent> events = listAppender.list;
        assertEquals(2, events.size());

        assertEquals(Level.INFO, events.get(0).getLevel());
        assertEquals("REST request: POST /api/v1/trainees", events.get(0).getFormattedMessage());

        ILoggingEvent responseEvent = events.get(1);
        assertEquals(Level.WARN, responseEvent.getLevel());
        String responseMsg = responseEvent.getFormattedMessage();
        assertTrue(responseMsg.contains("status=400"));
        assertTrue(responseMsg.contains("message='Request validation failed'"));
    }

    @Test
    void logs5xxResponsesAtErrorWithExceptionSimpleNameOrFallback() {
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/v1/trainees/John.Doe");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(500);

        interceptor.afterCompletion(request, response, new Object(), new RuntimeException("raw internal detail"));
        interceptor.afterCompletion(request, response, new Object(), null);

        List<ILoggingEvent> events = listAppender.list;
        assertEquals(2, events.size());

        ILoggingEvent withException = events.get(0);
        assertEquals(Level.ERROR, withException.getLevel());
        assertTrue(withException.getFormattedMessage().contains("status=500"));
        assertTrue(withException.getFormattedMessage().contains("durationMs=-1"));
        assertTrue(withException.getFormattedMessage().contains("message='RuntimeException'"));
        assertFalse(withException.getFormattedMessage().contains("raw internal detail"));

        ILoggingEvent withoutException = events.get(1);
        assertEquals(Level.ERROR, withoutException.getLevel());
        assertTrue(withoutException.getFormattedMessage().contains("status=500"));
        assertTrue(withoutException.getFormattedMessage().contains("message='Request failed'"));
    }
}