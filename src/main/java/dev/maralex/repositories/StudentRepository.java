package dev.maralex.repositories;

import dev.maralex.entities.StudentEntity;
import org.springframework.data.repository.CrudRepository;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends CrudRepository<StudentEntity, Long> {
    List<StudentEntity> findAllByGroupId(Long groupId);

    List<StudentEntity> findAllByGroupIdIn(List<Long> groupIds);

    Optional<StudentEntity> findByUserUsername(String username);

    boolean existsByFio(String fio);

    boolean existsByGroupId(Long groupId);
}
