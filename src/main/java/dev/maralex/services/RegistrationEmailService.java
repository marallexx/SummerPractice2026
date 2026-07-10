package dev.maralex.services;

import dev.maralex.entities.RegistrationRequestEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class RegistrationEmailService {

    private final JavaMailSender mailSender;
    private final String from;
    private final String frontendUrl;

    public RegistrationEmailService(JavaMailSender mailSender,
                                    @Value("${app.mail.from}") String from,
                                    @Value("${app.registration.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.frontendUrl = frontendUrl;
    }

    public void sendRegistrationLink(RegistrationRequestEntity request, String rawToken) {
        String registrationLink = UriComponentsBuilder.fromUriString(frontendUrl)
                .queryParam("registrationToken", rawToken)
                .build()
                .toUriString();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(request.getEmail());
        message.setSubject("Регистрация в учебном приложении");
        message.setText("""
                Здравствуйте, %s!

                Для завершения регистрации перейдите по ссылке:
                %s

                Ссылка действует до %s.
                Если вы не ожидали это письмо, ничего не делайте.
                """.formatted(request.getFullName(), registrationLink, request.getExpiresAt()));
        mailSender.send(message);
    }
}
