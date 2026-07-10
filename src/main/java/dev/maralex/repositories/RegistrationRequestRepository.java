package dev.maralex.repositories;

import dev.maralex.entities.RegistrationRequestEntity;
import dev.maralex.entities.RegistrationRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RegistrationRequestRepository extends JpaRepository<RegistrationRequestEntity, Long> {
    Optional<RegistrationRequestEntity> findByEmailIgnoreCase(String email);
    Optional<RegistrationRequestEntity> findByTokenHash(String tokenHash);
    List<RegistrationRequestEntity> findAllByStatusAndExpiresAtBefore(RegistrationRequestStatus status, LocalDateTime expiresAt);
}
