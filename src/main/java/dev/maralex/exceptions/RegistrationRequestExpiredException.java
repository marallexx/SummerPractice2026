package dev.maralex.exceptions;

public class RegistrationRequestExpiredException extends RuntimeException {
    public RegistrationRequestExpiredException() {
        super("Срок действия ссылки на регистрацию истёк. Обратитесь к администратору за новой заявкой.");
    }
}
