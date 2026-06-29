package dev.maralex;

import dev.maralex.entities.GroupEntity;
import dev.maralex.entities.StudentEntity;
import dev.maralex.entities.TeacherEntity;
import dev.maralex.repositories.GroupRepository;
import dev.maralex.repositories.StudentRepository;
import dev.maralex.repositories.TeacherRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.List;

//@Component
public class Initializer {

    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private TeacherRepository teacherRepository;
    @Autowired
    private GroupRepository groupRepository;

    @PostConstruct
    public void initial() {
        GroupEntity vm21 = getOrCreateGroup("VM-21");
        GroupEntity vm22 = getOrCreateGroup("VM-22");

        if (!teacherRepository.existsByFio("Петров Пётр Петрович")) {
            TeacherEntity teacher = new TeacherEntity();
            teacher.setFio("Петров Пётр Петрович");
            teacher.setPhoneNumber("+79991112233");
            teacher.setGroups(List.of(vm21, vm22));
            teacherRepository.save(teacher);
        }

        if (!studentRepository.existsByFio("Ivan Petrov")) { // или existsByFio / existsByName в зависимости от твоего поля
            StudentEntity student1 = new StudentEntity("Ivan Petrov", "+79001111111");
            student1.setGroup(vm21);
            studentRepository.save(student1);
        }

        if (!studentRepository.existsByFio("Stanislav Smirnov")) {
            StudentEntity student2 = new StudentEntity("Stanislav Smirnov", "+79002222222");
            student2.setGroup(vm22);
            studentRepository.save(student2);
        }
    }

    private GroupEntity getOrCreateGroup(String groupName) {
        return groupRepository.findByName(groupName)
                .orElseGet(() -> {
                    GroupEntity newGroup = new GroupEntity();
                    newGroup.setName(groupName);
                    return groupRepository.save(newGroup);
                });
    }
}