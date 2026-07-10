package dev.maralex.services;

import dev.maralex.dto.*;
import dev.maralex.entities.*;
import dev.maralex.exceptions.CsvImportValidationException;
import dev.maralex.exceptions.RegistrationRequestExpiredException;
import dev.maralex.exceptions.RegistrationRequestInvalidException;
import dev.maralex.repositories.GroupRepository;
import dev.maralex.repositories.RegistrationRequestRepository;
import dev.maralex.repositories.StudentRepository;
import dev.maralex.repositories.TeacherRepository;
import dev.maralex.repositories.UserRepository;
import dev.maralex.validation.PhoneValidator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class RegistrationRequestService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RegistrationRequestRepository registrationRequestRepository;
    private final UserRepository userRepository;
    private final GroupRepository groupRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegistrationEmailService registrationEmailService;
    private final int ttlHours;

    public RegistrationRequestService(RegistrationRequestRepository registrationRequestRepository,
                                      UserRepository userRepository,
                                      GroupRepository groupRepository,
                                      StudentRepository studentRepository,
                                      TeacherRepository teacherRepository,
                                      PasswordEncoder passwordEncoder,
                                      RegistrationEmailService registrationEmailService,
                                      @Value("${app.registration.request-ttl-hours}") int ttlHours) {
        this.registrationRequestRepository = registrationRequestRepository;
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.passwordEncoder = passwordEncoder;
        this.registrationEmailService = registrationEmailService;
        this.ttlHours = ttlHours;
    }

    /**
     * Imports all valid rows as registration requests. Syntax and business validation are atomic:
     * when at least one CSV row is invalid, no request is created and no email is sent.
     */
    @Transactional
    public RegistrationImportResponse importCsv(MultipartFile file) {
        List<RegistrationCandidate> candidates = parseAndValidateCsv(file);
        LocalDateTime now = LocalDateTime.now();
        expireRequests(now);

        List<CsvRowError> businessErrors = new ArrayList<>();
        for (RegistrationCandidate candidate : candidates) {
            if (userRepository.existsByEmailIgnoreCase(candidate.email())) {
                businessErrors.add(new CsvRowError(candidate.firstLine(), "Пользователь с email " + candidate.email() + " уже зарегистрирован"));
                continue;
            }

            registrationRequestRepository.findByEmailIgnoreCase(candidate.email()).ifPresent(existing -> {
                if (existing.getStatus() == RegistrationRequestStatus.PENDING && existing.getExpiresAt().isAfter(now)) {
                    businessErrors.add(new CsvRowError(candidate.firstLine(), "Для email " + candidate.email() + " уже существует активная заявка до " + existing.getExpiresAt()));
                }
                if (existing.getStatus() == RegistrationRequestStatus.COMPLETED) {
                    businessErrors.add(new CsvRowError(candidate.firstLine(), "Заявка для email " + candidate.email() + " уже была подтверждена"));
                }
            });
        }
        if (!businessErrors.isEmpty()) {
            throw new CsvImportValidationException(businessErrors);
        }

        List<SavedInvitation> savedInvitations = new ArrayList<>();
        for (RegistrationCandidate candidate : candidates) {
            String rawToken = generateToken();
            RegistrationRequestEntity request = registrationRequestRepository.findByEmailIgnoreCase(candidate.email())
                    .orElseGet(RegistrationRequestEntity::new);

            request.setFullName(candidate.fullName());
            request.setEmail(candidate.email());
            request.setRole(candidate.role());
            request.setGroups(new LinkedHashSet<>(candidate.groups()));
            request.setTokenHash(hash(rawToken));
            request.setStatus(RegistrationRequestStatus.PENDING);
            request.setCreatedAt(now);
            request.setConfirmedAt(null);
            request.setExpiresAt(now.plusHours(ttlHours));

            savedInvitations.add(new SavedInvitation(registrationRequestRepository.save(request), rawToken));
        }

        RegistrationImportResponse response = new RegistrationImportResponse();
        List<RegistrationImportItem> items = new ArrayList<>();
        int emailsSent = 0;

        for (SavedInvitation invitation : savedInvitations) {
            RegistrationRequestEntity request = invitation.request();
            RegistrationImportItem item = toImportItem(request);
            try {
                registrationEmailService.sendRegistrationLink(request, invitation.rawToken());
                item.setEmailSent(true);
                emailsSent++;
            } catch (MailException exception) {
                request.setStatus(RegistrationRequestStatus.EMAIL_FAILED);
                registrationRequestRepository.save(request);
                item.setEmailSent(false);
                item.setEmailError("Письмо не отправлено: " + exception.getMostSpecificCause().getMessage());
            }
            items.add(item);
        }

        response.setRequestsCreated(savedInvitations.size());
        response.setEmailsSent(emailsSent);
        response.setEmailsFailed(savedInvitations.size() - emailsSent);
        response.setItems(items);
        return response;
    }

    @Transactional
    public RegistrationRequestPreview preview(String rawToken) {
        RegistrationRequestEntity request = findActiveRequest(rawToken);
        RegistrationRequestPreview preview = new RegistrationRequestPreview();
        preview.setFullName(request.getFullName());
        preview.setEmail(request.getEmail());
        preview.setRole(request.getRole());
        preview.setExpiresAt(request.getExpiresAt());
        preview.setGroupNames(request.getGroups().stream().map(GroupEntity::getName).sorted().toList());
        return preview;
    }

    @Transactional
    public RegistrationConfirmationResponse confirm(RegistrationConfirmationRequest confirmation) {
        RegistrationRequestEntity request = findActiveRequest(confirmation.getToken());
        String username = confirmation.getUsername().trim();

        if (userRepository.existsByUsername(username)) {
            throw new RegistrationRequestInvalidException("Это имя пользователя уже занято");
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new RegistrationRequestInvalidException("Пользователь с этим email уже зарегистрирован");
        }

        UserEntity user = UserEntity.builder()
                .username(username)
                .email(request.getEmail())
                .password(passwordEncoder.encode(confirmation.getPassword()))
                .role(request.getRole())
                .enabled(true)
                .build();
        UserEntity savedUser = userRepository.save(user);

        if (request.getRole() == Role.STUDENT) {
            GroupEntity group = request.getGroups().iterator().next();
            StudentEntity student = new StudentEntity();
            student.setUser(savedUser);
            student.setFio(request.getFullName());
            student.setPhoneNumber(confirmation.getPhoneNumber());
            student.setGroup(group);
            studentRepository.save(student);
        } else if (request.getRole() == Role.TEACHER) {
            TeacherEntity teacher = new TeacherEntity();
            teacher.setUser(savedUser);
            teacher.setFio(request.getFullName());
            teacher.setPhoneNumber(confirmation.getPhoneNumber());
            teacher.setGroups(new ArrayList<>(request.getGroups()));
            teacherRepository.save(teacher);
        } else {
            throw new RegistrationRequestInvalidException("Через заявку нельзя зарегистрировать администратора");
        }

        request.setStatus(RegistrationRequestStatus.COMPLETED);
        request.setConfirmedAt(LocalDateTime.now());
        registrationRequestRepository.save(request);

        return new RegistrationConfirmationResponse("Регистрация успешно завершена", username);
    }

    /** Runs every 15 minutes. Expired requests are retained for audit but cannot be confirmed. */
    @Scheduled(fixedDelayString = "${app.registration.expiration-check-ms:900000}")
    @Transactional
    public void revokeExpiredRequests() {
        expireRequests(LocalDateTime.now());
    }

    private RegistrationRequestEntity findActiveRequest(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new RegistrationRequestInvalidException("Ссылка регистрации некорректна");
        }

        RegistrationRequestEntity request = registrationRequestRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new RegistrationRequestInvalidException("Ссылка регистрации не найдена или уже отозвана"));

        if (request.getStatus() == RegistrationRequestStatus.PENDING && !request.getExpiresAt().isAfter(LocalDateTime.now())) {
            request.setStatus(RegistrationRequestStatus.EXPIRED);
            registrationRequestRepository.save(request);
            throw new RegistrationRequestExpiredException();
        }
        if (request.getStatus() == RegistrationRequestStatus.EXPIRED) {
            throw new RegistrationRequestExpiredException();
        }
        if (request.getStatus() != RegistrationRequestStatus.PENDING) {
            throw new RegistrationRequestInvalidException("Эта ссылка уже неактивна");
        }
        return request;
    }

    private void expireRequests(LocalDateTime now) {
        registrationRequestRepository
                .findAllByStatusAndExpiresAtBefore(RegistrationRequestStatus.PENDING, now)
                .forEach(request -> request.setStatus(RegistrationRequestStatus.EXPIRED));
    }

    private List<RegistrationCandidate> parseAndValidateCsv(MultipartFile file) {
        List<CsvRowError> errors = new ArrayList<>();
        if (file == null || file.isEmpty()) {
            throw new CsvImportValidationException(List.of(new CsvRowError(0, "Нужно передать непустой CSV-файл")));
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new CsvImportValidationException(List.of(new CsvRowError(0, "Размер CSV-файла не должен превышать 5 МБ")));
        }

        Map<String, RegistrationCandidate> candidates = new LinkedHashMap<>();
        try {
            String csvText = new String(file.getBytes(), StandardCharsets.UTF_8);
            char delimiter = detectDelimiter(csvText);
            try (CSVParser parser = CSVFormat.DEFAULT.builder()
                    .setDelimiter(delimiter)
                    .setTrim(true)
                    .setIgnoreEmptyLines(true)
                    .build()
                    .parse(new StringReader(csvText))) {

                boolean firstDataRow = true;
                for (CSVRecord record : parser) {
                    int line = (int) record.getRecordNumber();
                    if (firstDataRow && looksLikeHeader(record)) {
                        firstDataRow = false;
                        continue;
                    }
                    firstDataRow = false;

                    if (record.size() != 4) {
                        errors.add(new CsvRowError(line, "Ожидаются ровно 4 колонки: ФИО, роль, email, группа"));
                        continue;
                    }

                    String fullName = normalize(record.get(0));
                    Role role = parseRole(normalize(record.get(1)), line, errors);
                    String email = normalize(record.get(2)).toLowerCase(Locale.ROOT);
                    String groupName = normalize(record.get(3));

                    if (fullName.isBlank()) {
                        errors.add(new CsvRowError(line, "ФИО не может быть пустым"));
                    } else if (fullName.length() > 255) {
                        errors.add(new CsvRowError(line, "ФИО не должно превышать 255 символов"));
                    }
                    if (!EMAIL_PATTERN.matcher(email).matches()) {
                        errors.add(new CsvRowError(line, "Некорректный email: " + email));
                    }
                    if (groupName.isBlank()) {
                        errors.add(new CsvRowError(line, "Название группы не может быть пустым"));
                    }
                    if (role == null || fullName.isBlank() || !EMAIL_PATTERN.matcher(email).matches() || groupName.isBlank()) {
                        continue;
                    }

                    GroupEntity group = groupRepository.findByName(groupName).orElse(null);
                    if (group == null) {
                        errors.add(new CsvRowError(line, "Группа '" + groupName + "' не существует"));
                        continue;
                    }

                    RegistrationCandidate existing = candidates.get(email);
                    if (existing == null) {
                        candidates.put(email, new RegistrationCandidate(fullName, email, role, new LinkedHashSet<>(Set.of(group)), line));
                        continue;
                    }
                    if (existing.role() != role || !existing.fullName().equalsIgnoreCase(fullName)) {
                        errors.add(new CsvRowError(line, "Повторяющийся email должен иметь одинаковые ФИО и роль"));
                        continue;
                    }
                    if (role == Role.STUDENT && !existing.groups().contains(group)) {
                        errors.add(new CsvRowError(line, "Студент может быть указан только с одной группой"));
                        continue;
                    }
                    if (!existing.groups().add(group)) {
                        errors.add(new CsvRowError(line, "Дублирующая строка для email " + email));
                    }
                }
            }
        } catch (IOException exception) {
            throw new CsvImportValidationException(List.of(new CsvRowError(0, "Не удалось прочитать CSV-файл: " + exception.getMessage())));
        }

        if (candidates.isEmpty() && errors.isEmpty()) {
            errors.add(new CsvRowError(0, "CSV-файл не содержит строк с заявками"));
        }
        if (!errors.isEmpty()) {
            throw new CsvImportValidationException(errors);
        }
        return new ArrayList<>(candidates.values());
    }

    private char detectDelimiter(String csvText) {
        String firstNonEmptyLine = Arrays.stream(csvText.split("\\R"))
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse("");
        return firstNonEmptyLine.chars().filter(ch -> ch == ';').count()
                > firstNonEmptyLine.chars().filter(ch -> ch == ',').count() ? ';' : ',';
    }

    private boolean looksLikeHeader(CSVRecord record) {
        if (record.size() != 4) return false;
        String first = normalize(record.get(0)).toLowerCase(Locale.ROOT);
        String second = normalize(record.get(1)).toLowerCase(Locale.ROOT);
        return Set.of("фио", "fio", "full name", "full_name").contains(first)
                && Set.of("роль", "role").contains(second);
    }

    private Role parseRole(String rawRole, int line, List<CsvRowError> errors) {
        String normalized = rawRole.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "student", "студент" -> Role.STUDENT;
            case "teacher", "преподаватель" -> Role.TEACHER;
            default -> {
                errors.add(new CsvRowError(line, "Роль должна быть STUDENT/TEACHER или Студент/Преподаватель"));
                yield null;
            }
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.replace('﻿', ' ').trim().replaceAll("\\s+", " ");
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte valueByte : digest) {
                result.append(String.format("%02x", valueByte));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }

    private RegistrationImportItem toImportItem(RegistrationRequestEntity request) {
        RegistrationImportItem item = new RegistrationImportItem();
        item.setEmail(request.getEmail());
        item.setFullName(request.getFullName());
        item.setRole(request.getRole());
        item.setGroupNames(request.getGroups().stream().map(GroupEntity::getName).sorted().toList());
        item.setExpiresAt(request.getExpiresAt());
        return item;
    }

    private record SavedInvitation(RegistrationRequestEntity request, String rawToken) { }

    private record RegistrationCandidate(String fullName,
                                         String email,
                                         Role role,
                                         Set<GroupEntity> groups,
                                         int firstLine) { }
}
