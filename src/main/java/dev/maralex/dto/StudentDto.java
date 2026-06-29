package dev.maralex.dto;

public class StudentDto {
    private Long id;
    private String fio;
    private String groupName;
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