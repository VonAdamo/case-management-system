package org.group1.projectbackend.exception;

public class AiServiceUnavailableException extends ChatServiceException {

    public AiServiceUnavailableException(String message) {
        super(message);
    }

    public AiServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
