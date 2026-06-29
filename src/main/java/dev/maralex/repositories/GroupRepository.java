package dev.maralex.repositories;

import dev.maralex.entities.GroupEntity;
import org.springframework.data.repository.CrudRepository;
import java.util.Optional;

public interface GroupRepository extends CrudRepository<GroupEntity, Long> {
    Optional<GroupEntity> findByName(String name);
}