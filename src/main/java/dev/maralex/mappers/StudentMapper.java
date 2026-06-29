package dev.maralex.mappers;

import dev.maralex.dto.StudentDto;
import dev.maralex.entities.StudentEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(componentModel = "spring")
public interface StudentMapper {

    @Mapping(source = "group.name", target = "groupName")
    StudentDto toDto(StudentEntity entity);

    @Mapping(target = "group", ignore = true)
    StudentEntity toEntity(StudentDto dto);

    List<StudentDto> toDtoList(List<StudentEntity> entities);
}