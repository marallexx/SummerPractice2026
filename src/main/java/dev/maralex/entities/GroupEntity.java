package dev.maralex.entities;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "groups")
public class GroupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    @ManyToMany(mappedBy = "groups")
    private List<TeacherEntity> teachers;

    public GroupEntity(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public GroupEntity(Long id, String name, List<TeacherEntity> teachers) {
        this.id = id;
        this.name = name;
        this.teachers = teachers;
    }

    public GroupEntity() {

    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setTeachers(List<TeacherEntity> teachers) {
        this.teachers = teachers;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<TeacherEntity> getTeachers() {
        return teachers;
    }
}