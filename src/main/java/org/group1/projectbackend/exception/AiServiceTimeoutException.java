package org.group1.projectbackend.exception;

public class AiServiceTimeoutException extends ChatServiceException {

    public AiServiceTimeoutException(String message) {
        super(message);
    }

    public AiServiceTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
