package com.gym.crm.web.auth;

import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.facade.GymFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

@Slf4j
@Component
public class BasicAuthInterceptor implements HandlerInterceptor {

    private static final String BASIC_PREFIX = "Basic ";

    private final GymFacade gymFacade;

    public BasicAuthInterceptor(GymFacade gymFacade) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (isPublicEndpoint(request)) {
            return true;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.regionMatches(true, 0, BASIC_PREFIX, 0, BASIC_PREFIX.length())) {
            log.warn("Missing or non-Basic Authorization header for {} {}", request.getMethod(), request.getRequestURI());
            throw new AuthenticationException("Missing or invalid Authorization header");
        }

        String encoded = authHeader.substring(BASIC_PREFIX.length()).trim();
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            log.warn("Malformed Base64 Authorization header for {} {}", request.getMethod(), request.getRequestURI());
            throw new AuthenticationException("Malformed Basic Authorization header");
        }

        int separatorIndex = decoded.indexOf(':');
        if (separatorIndex <= 0 || separatorIndex == decoded.length() - 1) {
            log.warn("Malformed Basic credentials format for {} {}", request.getMethod(), request.getRequestURI());
            throw new AuthenticationException("Invalid credentials format");
        }

        String username = decoded.substring(0, separatorIndex).trim();
        String password = decoded.substring(separatorIndex + 1);
        if (username.isEmpty() || password.isEmpty()) {
            throw new AuthenticationException("Invalid credentials");
        }

        if (!gymFacade.authenticateUser(username, password)) {
            log.warn("Authentication failed for username='{}' on {} {}",
                    username, request.getMethod(), request.getRequestURI());
            throw new AuthenticationException("Invalid username or password");
        }

        request.setAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE, new AuthenticatedUser(username, password));
        return true;
    }

    private boolean isPublicEndpoint(HttpServletRequest request) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return false;
        }
        String path = normalizePath(request);
        return "/api/v1/trainees".equals(path)
                || "/api/v1/trainers".equals(path)
                || "/api/v1/users/login".equals(path);
    }

    private String normalizePath(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }
}