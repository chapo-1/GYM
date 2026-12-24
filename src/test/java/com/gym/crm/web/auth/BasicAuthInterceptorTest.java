package com.gym.crm.web.auth;

import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.facade.GymFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BasicAuthInterceptorTest {

    @Mock
    private GymFacade gymFacade;

    private BasicAuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new BasicAuthInterceptor(gymFacade);
    }

    @Test
    void allowsPublicPostEndpointsWithoutAuthHeader() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        MockHttpServletRequest regTrainee = new MockHttpServletRequest("POST", "/api/v1/trainees");
        MockHttpServletRequest regTrainer = new MockHttpServletRequest("POST", "/gym/api/v1/trainers/");
        regTrainer.setContextPath("/gym");
        MockHttpServletRequest login = new MockHttpServletRequest("POST", "/api/v1/users/login");

        assertTrue(interceptor.preHandle(regTrainee, response, new Object()));
        assertTrue(interceptor.preHandle(regTrainer, response, new Object()));
        assertTrue(interceptor.preHandle(login, response, new Object()));
        verifyNoInteractions(gymFacade);
    }

    @Test
    void rejectsMissingOrMalformedAuthorizationHeaders() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        MockHttpServletRequest noHeader = new MockHttpServletRequest("GET", "/api/v1/training-types");
        assertThrows(AuthenticationException.class, () -> interceptor.preHandle(noHeader, response, new Object()));

        MockHttpServletRequest bearer = new MockHttpServletRequest("GET", "/api/v1/training-types");
        bearer.addHeader(HttpHeaders.AUTHORIZATION, "Bearer some-token");
        assertThrows(AuthenticationException.class, () -> interceptor.preHandle(bearer, response, new Object()));

        MockHttpServletRequest badBase64 = new MockHttpServletRequest("GET", "/api/v1/training-types");
        badBase64.addHeader(HttpHeaders.AUTHORIZATION, "Basic !!!not-base64!!!");
        assertThrows(AuthenticationException.class, () -> interceptor.preHandle(badBase64, response, new Object()));

        MockHttpServletRequest noColon = new MockHttpServletRequest("GET", "/api/v1/training-types");
        noColon.addHeader(HttpHeaders.AUTHORIZATION, basicHeader("justUsername"));
        assertThrows(AuthenticationException.class, () -> interceptor.preHandle(noColon, response, new Object()));

        MockHttpServletRequest blankUser = new MockHttpServletRequest("GET", "/api/v1/training-types");
        blankUser.addHeader(HttpHeaders.AUTHORIZATION, basicHeader("   :secret"));
        assertThrows(AuthenticationException.class, () -> interceptor.preHandle(blankUser, response, new Object()));
    }

    @Test
    void rejectsInvalidCredentialsAndAcceptsValidCredentials() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(gymFacade.authenticateUser("John.Doe", "wrong")).thenReturn(false);
        when(gymFacade.authenticateUser("John.Doe", "pass123456")).thenReturn(true);

        MockHttpServletRequest invalidReq = new MockHttpServletRequest("GET", "/api/v1/trainees/John.Doe");
        invalidReq.addHeader(HttpHeaders.AUTHORIZATION, basicHeader("John.Doe:wrong"));
        assertThrows(AuthenticationException.class, () -> interceptor.preHandle(invalidReq, response, new Object()));

        MockHttpServletRequest validReq = new MockHttpServletRequest("GET", "/api/v1/trainees/John.Doe");
        validReq.addHeader(HttpHeaders.AUTHORIZATION, basicHeader("John.Doe:pass123456"));
        assertTrue(interceptor.preHandle(validReq, response, new Object()));

        AuthenticatedUser attr = (AuthenticatedUser) validReq.getAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE);
        assertNotNull(attr);
        assertEquals("John.Doe", attr.username());
        assertEquals("pass123456", attr.password());
        assertFalse(attr.toString().contains("pass123456"));
    }

    private String basicHeader(String raw) {
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}