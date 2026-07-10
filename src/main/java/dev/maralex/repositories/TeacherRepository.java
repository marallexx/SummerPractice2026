package dev.maralex.repositories;

import dev.maralex.entities.TeacherEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface TeacherRepository extends CrudRepository<TeacherEntity, Long> {
    boolean existsByFio(String fio);

    Optional<TeacherEntity> findByUserUsername(String username);

    List<TeacherEntity> findDistinctByGroupsId(Long groupId);
}
