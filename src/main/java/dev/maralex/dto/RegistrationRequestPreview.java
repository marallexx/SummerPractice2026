package dev.maralex.dto;

import dev.maralex.entities.Role;

import java.time.LocalDateTime;
import java.util.List;

public class RegistrationRequestPreview {
    private String fullName;
    private String email;
    private Role role;
    private List<String> groupNames;
    private LocalDateTime expiresAt;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public List<String> getGroupNames() { return groupNames; }
    public void setGroupNames(List<String> groupNames) { this.groupNames = groupNames; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
