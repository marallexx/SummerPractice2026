package dev.maralex.dto;

import jakarta.validation.constraints.NotBlank;

public class GroupDto {
    private Long id;

    @NotBlank(message = "Group name cannot be empty")
    private String name;

    public GroupDto() {
    }

    public GroupDto(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
