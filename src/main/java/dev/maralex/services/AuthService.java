package dev.maralex.services;

import dev.maralex.dto.JwtResponse;
import dev.maralex.dto.LoginRequest;
import dev.maralex.dto.RegisterRequest;
import dev.maralex.dto.TokenRefreshRequest;
import dev.maralex.entities.RefreshTokenEntity;
import dev.maralex.entities.Role;
import dev.maralex.entities.UserEntity;
import dev.maralex.entities.StudentEntity;
import dev.maralex.entities.TeacherEntity;
import dev.maralex.repositories.RefreshTokenRepository;
import dev.maralex.repositories.UserRepository;
import dev.maralex.repositories.StudentRepository;
import dev.maralex.repositories.TeacherRepository;
import dev.maralex.security.JwtService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshTokenRepository refreshTokenRepository;

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       UserDetailsService userDetailsService,
                       RefreshTokenService refreshTokenService,
                       RefreshTokenRepository refreshTokenRepository,
                       StudentRepository studentRepository,
                       TeacherRepository teacherRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.refreshTokenService = refreshTokenService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
    }

    @Transactional
    public String register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username is already taken!");
        }

        Role role = Role.valueOf(request.getRole());

        UserEntity user = UserEntity.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .enabled(true)
                .build();

        UserEntity savedUser = userRepository.save(user);

        if (role == Role.STUDENT) {
            StudentEntity student = new StudentEntity();
            student.setUser(savedUser);
            student.setFio("Не заполнено");
            student.setPhoneNumber("+0000000000");
            studentRepository.save(student);
        } else if (role == Role.TEACHER) {
            TeacherEntity teacher = new TeacherEntity();
            teacher.setUser(savedUser);
            teacher.setFio("Не заполнено");
            teacher.setPhoneNumber("+0000000000");
            teacherRepository.save(teacher);
        }

        return "User registered successfully!";
    }

    public JwtResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());
        String accessToken = jwtService.generateToken(userDetails);
        var refreshToken = refreshTokenService.createRefreshToken(userDetails.getUsername());

        return new JwtResponse(accessToken, refreshToken.getToken());
    }

    @Transactional
    public JwtResponse refreshToken(TokenRefreshRequest request) {
        return refreshTokenRepository.findByToken(request.getRefreshToken())
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshTokenEntity::getUser)
                .map(user -> {
                    UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
                    String newAccessToken = jwtService.generateToken(userDetails);
                    return new JwtResponse(newAccessToken, request.getRefreshToken());
                })
                .orElseThrow(() -> new RuntimeException("Указанный Refresh Token отсутствует в базе данных"));
    }
}