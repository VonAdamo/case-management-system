package org.group1.projectbackend.exception;

public class OpenAiApiException extends ChatServiceException {

    public OpenAiApiException(String message) {
        super(message);
    }

    public OpenAiApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
