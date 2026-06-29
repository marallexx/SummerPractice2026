package dev.maralex.repositories;

import dev.maralex.entities.StudentEntity;
import org.springframework.data.repository.CrudRepository;
import java.util.List;

public interface StudentRepository extends CrudRepository<StudentEntity, Long> {
    List<StudentEntity> findAllByGroupId(Long groupId);

    List<StudentEntity> findAllByGroupIdIn(List<Long> groupIds);

    boolean existsByFio(String fio);
}