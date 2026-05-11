package org.group1.projectbackend.exception;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Resource not found";
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "timestamp", LocalDateTime.now(),
                        "status", HttpStatus.NOT_FOUND.value(),
                        "error", "Not Found",
                        "message", message
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        fieldError -> fieldError.getField(),
                        fieldError -> fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : "Invalid value",
                        (first, second) -> first
                ));

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "timestamp", LocalDateTime.now(),
                        "status", HttpStatus.BAD_REQUEST.value(),
                        "error", "Validation Failed",
                        "message", "Request validation failed",
                        "fieldErrors", fieldErrors
                ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Invalid request";

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "timestamp", LocalDateTime.now(),
                        "status", HttpStatus.BAD_REQUEST.value(),
                        "error", "Bad Request",
                        "message", message
                ));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalState(IllegalStateException ex) {
        logger.error("Unhandled illegal state exception", ex);

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "Internal server error"
        );
    }

    @ExceptionHandler(AiServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleAiServiceUnavailable(AiServiceUnavailableException ex) {
        logger.error("AI service unavailable", ex);

        String message = ex.getMessage() != null
                ? ex.getMessage()
                : "The AI service could not be reached. Please try again later.";

        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI service unavailable",
                message
        );
    }

    @ExceptionHandler(AiServiceTimeoutException.class)
    public ResponseEntity<Map<String, Object>> handleAiServiceTimeout(AiServiceTimeoutException ex) {
        logger.error("AI service timeout", ex);

        String message = ex.getMessage() != null
                ? ex.getMessage()
                : "The AI service timed out. Please try again later.";

        return buildErrorResponse(
                HttpStatus.GATEWAY_TIMEOUT,
                "AI service timeout",
                message
        );
    }

    @ExceptionHandler(OpenAiApiException.class)
    public ResponseEntity<Map<String, Object>> handleOpenAiApiException(OpenAiApiException ex) {
        logger.error("OpenAI API error", ex);

        String message = ex.getMessage() != null
                ? ex.getMessage()
                : "The AI service returned an error. Please try again later.";

        return buildErrorResponse(
                HttpStatus.BAD_GATEWAY,
                "AI service error",
                message
        );
    }

    @ExceptionHandler(ChatServiceException.class)
    public ResponseEntity<Map<String, Object>> handleChatServiceException(ChatServiceException ex) {
        logger.error("Chat service exception", ex);

        String message = ex.getMessage() != null ? ex.getMessage() : "Chat service error";

        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI service unavailable",
                message
        );
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status,
            String error,
            String message
    ) {
        return ResponseEntity.status(status)
                .body(Map.of(
                        "timestamp", LocalDateTime.now(),
                        "status", status.value(),
                        "error", error,
                        "message", message
                ));
    }
}
