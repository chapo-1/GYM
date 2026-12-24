package com.gym.crm.web.error;

import com.gym.crm.exception.AccessDeniedException;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.web.logging.RestLoggingInterceptor;
import com.gym.crm.web.logging.TransactionIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String ERROR_TYPE_PREFIX = "https://gym-crm.local/errors/";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex,
                                                                   HttpServletRequest request) {
        Map<String, String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        err -> err.getDefaultMessage() != null ? err.getDefaultMessage() : "Invalid value",
                        (first, second) -> first + "; " + second,
                        LinkedHashMap::new
                ));
        String detail = "Request validation failed";
        log.warn("Validation failed on {}: {}", request.getRequestURI(), fieldErrors.keySet());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "validation-error", detail, request, fieldErrors, null);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(HandlerMethodValidationException ex,
                                                                   HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> {
            String paramName = result.getMethodParameter().getParameterName();
            String key = paramName != null ? paramName : "parameter";
            String messages = result.getResolvableErrors().stream()
                    .map(err -> err.getDefaultMessage() != null ? err.getDefaultMessage() : "Invalid value")
                    .collect(Collectors.joining("; "));
            fieldErrors.put(key, messages);
        });
        String detail = "Request parameter validation failed";
        log.warn("Method parameter validation failed on {}: {}", request.getRequestURI(), fieldErrors.keySet());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "validation-error", detail, request, fieldErrors, null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex,
                                                                 HttpServletRequest request) {
        String detail = "Malformed JSON request or unexpected field type";
        log.warn("Unreadable request body on {}: {}",
                request.getRequestURI(),
                ex.getMostSpecificCause().getClass().getSimpleName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "malformed-request", detail, request, null, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest request) {
        String detail = "Invalid value for parameter '" + ex.getName() + "'";
        log.warn("Type mismatch on {} for parameter '{}'", request.getRequestURI(), ex.getName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "invalid-parameter", detail, request, null, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParam(MissingServletRequestParameterException ex,
                                                               HttpServletRequest request) {
        String detail = "Missing required request parameter '" + ex.getParameterName() + "'";
        log.warn("Missing parameter '{}' on {}", ex.getParameterName(), request.getRequestURI());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "missing-parameter", detail, request, null, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException ex,
                                                                  HttpServletRequest request) {
        String detail = ex.getMessage() != null ? ex.getMessage() : "Invalid request argument";
        log.warn("Invalid argument on {}: {}", request.getRequestURI(), detail);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "invalid-argument", detail, request, null, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException ex,
                                                                 HttpServletRequest request) {
        String detail = ex.getMessage() != null ? ex.getMessage() : "Authentication required";
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Gym CRM\"");
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "authentication-failed", detail, request, null, headers);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex,
                                                               HttpServletRequest request) {
        String detail = ex.getMessage() != null ? ex.getMessage() : "Access denied";
        log.warn("Access denied on {}: {}", request.getRequestURI(), detail);
        return buildErrorResponse(HttpStatus.FORBIDDEN, "access-denied", detail, request, null, null);
    }

    @ExceptionHandler({EntityNotFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(Exception ex, HttpServletRequest request) {
        String detail = ex instanceof EntityNotFoundException && ex.getMessage() != null
                ? ex.getMessage()
                : "Requested resource was not found";
        log.warn("Resource not found on {}: {}", request.getRequestURI(), detail);
        return buildErrorResponse(HttpStatus.NOT_FOUND, "not-found", detail, request, null, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                                   HttpServletRequest request) {
        String detail = "HTTP method '" + ex.getMethod() + "' is not supported for this endpoint";
        log.warn("Method not allowed on {}: {}", request.getRequestURI(), ex.getMethod());
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, "method-not-allowed", detail, request, null, null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
                                                                       HttpServletRequest request) {
        String detail = "Unsupported Content-Type; expected application/json";
        log.warn("Unsupported media type on {}: {}", request.getRequestURI(), ex.getContentType());
        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupported-media-type", detail, request, null, null);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleConflictState(IllegalStateException ex,
                                                                HttpServletRequest request) {
        String detail = ex.getMessage() != null ? ex.getMessage() : "Operation conflicts with current resource state";
        log.warn("State conflict on {}: {}", request.getRequestURI(), detail);
        return buildErrorResponse(HttpStatus.CONFLICT, "state-conflict", detail, request, null, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex,
                                                                HttpServletRequest request) {
        String detail = "Operation conflicts with existing data constraints";
        log.warn("Data integrity violation on {}", request.getRequestURI(), ex);
        return buildErrorResponse(HttpStatus.CONFLICT, "data-conflict", detail, request, null, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        String detail = "An unexpected internal error occurred";
        log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", detail, request, null, null);
    }

    private ResponseEntity<ApiErrorResponse> buildErrorResponse(HttpStatus status,
                                                                String errorCode,
                                                                String detail,
                                                                HttpServletRequest request,
                                                                Map<String, String> fieldErrors,
                                                                HttpHeaders extraHeaders) {
        request.setAttribute(RestLoggingInterceptor.ERROR_MESSAGE_ATTRIBUTE, detail);

        ApiErrorResponse body = new ApiErrorResponse(
                ERROR_TYPE_PREFIX + errorCode,
                status.getReasonPhrase(),
                status.value(),
                detail,
                request.getRequestURI(),
                Instant.now(),
                MDC.get(TransactionIdFilter.MDC_KEY),
                fieldErrors
        );

        ResponseEntity.BodyBuilder builder = ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (extraHeaders != null) {
            builder.headers(extraHeaders);
        }
        return builder.body(body);
    }
}