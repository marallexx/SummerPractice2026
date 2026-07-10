package dev.maralex.exceptions;

public class RegistrationRequestInvalidException extends RuntimeException {
    public RegistrationRequestInvalidException(String message) {
        super(message);
    }
}
