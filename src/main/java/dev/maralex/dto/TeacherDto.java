package dev.maralex.dto;

import dev.maralex.validation.ValidPhone;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class TeacherDto {
    private Long id;

    @NotBlank(message = "ФИО не может быть пустым")
    private String fio;

    @ValidPhone
    private String phoneNumber;

    private List<String> groupNames;

    /** True only for the profile that belongs to the authenticated user. */
    private boolean currentUser;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFio() { return fio; }
    public void setFio(String fio) { this.fio = fio; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public List<String> getGroupNames() { return groupNames; }
    public void setGroupNames(List<String> groupNames) { this.groupNames = groupNames; }

    public boolean isCurrentUser() { return currentUser; }
    public void setCurrentUser(boolean currentUser) { this.currentUser = currentUser; }
}
