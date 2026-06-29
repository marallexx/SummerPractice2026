package dev.maralex.dto;

import dev.maralex.entities.Role;

public class UserDto {
    private Long id;
    private String fio;
    private Role role;

    public UserDto(Long id, String fio, Role role) {
        this.id = id;
        this.fio = fio;
        this.role = role;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFio() { return fio; }
    public void setFio(String fio) { this.fio = fio; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}