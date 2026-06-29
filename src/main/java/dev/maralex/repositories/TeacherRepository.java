package dev.maralex.repositories;

import dev.maralex.entities.TeacherEntity;
import org.springframework.data.repository.CrudRepository;

public interface TeacherRepository extends CrudRepository<TeacherEntity, Long> {
    boolean existsByFio(String fio);
}