package com.gym.crm.web.logging;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

@Slf4j
@Component
public class RestLoggingInterceptor implements HandlerInterceptor {

    public static final String ERROR_MESSAGE_ATTRIBUTE = RestLoggingInterceptor.class.getName() + ".ERROR_MESSAGE";
    private static final String START_TIME_ATTRIBUTE = RestLoggingInterceptor.class.getName() + ".START_TIME";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_ATTRIBUTE, System.nanoTime());

        String query = sanitizeQueryString(request.getQueryString());
        if (query.isEmpty()) {
            log.info("REST request: {} {}", request.getMethod(), request.getRequestURI());
        } else {
            log.info("REST request: {} {}?{}", request.getMethod(), request.getRequestURI(), query);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        long durationMs = computeDurationMs(request);
        int status = response.getStatus();
        String errorMessage = resolveErrorMessage(request, ex);

        if (status >= 500) {
            log.error("REST response: {} {} -> status={}, durationMs={}, message='{}'",
                    request.getMethod(), request.getRequestURI(), status, durationMs, errorMessage);
        } else if (status >= 400) {
            log.warn("REST response: {} {} -> status={}, durationMs={}, message='{}'",
                    request.getMethod(), request.getRequestURI(), status, durationMs, errorMessage);
        } else {
            log.info("REST response: {} {} -> status={}, durationMs={}, message='OK'",
                    request.getMethod(), request.getRequestURI(), status, durationMs);
        }
    }

    private long computeDurationMs(HttpServletRequest request) {
        Object startAttr = request.getAttribute(START_TIME_ATTRIBUTE);
        if (startAttr instanceof Long startNanos) {
            return (System.nanoTime() - startNanos) / 1_000_000L;
        }
        return -1L;
    }

    private String resolveErrorMessage(HttpServletRequest request, Exception ex) {
        Object handledMessage = request.getAttribute(ERROR_MESSAGE_ATTRIBUTE);
        if (handledMessage instanceof String msg && !msg.isBlank()) {
            return msg;
        }
        if (ex != null) {
            return ex.getClass().getSimpleName();
        }
        return "Request failed";
    }

    private String sanitizeQueryString(String queryString) {
        if (queryString == null || queryString.isBlank()) {
            return "";
        }
        return Arrays.stream(queryString.split("&"))
                .map(pair -> {
                    int eq = pair.indexOf('=');
                    String key = eq >= 0 ? pair.substring(0, eq) : pair;
                    String lower = key.toLowerCase(Locale.ROOT);
                    if (lower.contains("password") || lower.contains("token") || lower.contains("secret")) {
                        return key + "=[PROTECTED]";
                    }
                    return pair;
                })
                .collect(Collectors.joining("&"));
    }
}