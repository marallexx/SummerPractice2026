package dev.maralex.dto;

import dev.maralex.validation.ValidPhone;
import jakarta.validation.constraints.NotBlank;

public class StudentDto {
    private Long id;
    @NotBlank(message = "ФИО не может быть пустым")
    private String fio;
    private String groupName;
    @ValidPhone
    private String phoneNumber;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFio() { return fio; }
    public void setFio(String fio) { this.fio = fio; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
}