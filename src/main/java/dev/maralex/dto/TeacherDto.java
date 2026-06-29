package dev.maralex.dto;

import java.util.List;

public class TeacherDto {
    private Long id;
    private String fio;
    private String phoneNumber;
    private List<String> groupNames; // Список названий групп, у которых он ведет

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFio() { return fio; }
    public void setFio(String fio) { this.fio = fio; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public List<String> getGroupNames() { return groupNames; }
    public void setGroupNames(List<String> groupNames) { this.groupNames = groupNames; }
}