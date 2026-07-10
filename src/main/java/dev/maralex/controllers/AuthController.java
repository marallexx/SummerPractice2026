package dev.maralex.controllers;

import dev.maralex.dto.*;
import dev.maralex.services.AuthService;
import dev.maralex.services.RegistrationRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;
    private final RegistrationRequestService registrationRequestService;

    public AuthController(AuthService authService, RegistrationRequestService registrationRequestService) {
        this.authService = authService;
        this.registrationRequestService = registrationRequestService;
    }

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<JwtResponse> refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request));
    }

    @GetMapping("/registration-requests/preview")
    public ResponseEntity<RegistrationRequestPreview> previewRegistration(@RequestParam String token) {
        return ResponseEntity.ok(registrationRequestService.preview(token));
    }

    @PostMapping("/registration-requests/confirm")
    public ResponseEntity<RegistrationConfirmationResponse> confirmRegistration(
            @Valid @RequestBody RegistrationConfirmationRequest request) {
        return ResponseEntity.ok(registrationRequestService.confirm(request));
    }
}
