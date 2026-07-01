package dev.maralex.entities;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "teachers")
public class TeacherEntity {

    public TeacherEntity(Long id, String fio, String phoneNumber, List<GroupEntity> groups) {
        this.id = id;
        this.fio = fio;
        this.phoneNumber = phoneNumber;
        this.groups = groups;
    }

    public TeacherEntity(Long id, String fio, String phoneNumber) {
        this.id = id;
        this.fio = fio;
        this.phoneNumber = phoneNumber;
    }

    public TeacherEntity() { }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fio;
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    private Role role = Role.TEACHER;

    @ManyToMany
    @JoinTable(
            name = "teachers_groups",
            joinColumns = @JoinColumn(name = "teacher_id"),
            inverseJoinColumns = @JoinColumn(name = "group_id")
    )
    private List<GroupEntity> groups;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private UserEntity user;

    public void setId(Long id) {
        this.id = id;
    }

    public void setFio(String fio) {
        this.fio = fio;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public void setGroups(List<GroupEntity> groups) {
        this.groups = groups;
    }

    public Long getId() {
        return id;
    }

    public String getFio() {
        return fio;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public Role getRole() {
        return role;
    }

    public List<GroupEntity> getGroups() {
        return groups;
    }

    public UserEntity getUser() { return user; }

    public void setUser(UserEntity user) { this.user = user; }
}