package dev.maralex;

import dev.maralex.dto.Student;
import dev.maralex.repositories.StudentRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class Initializer {

    @Autowired
    private StudentRepository studentRepository;

    @PostConstruct
    public void initial() {

        studentRepository.save(new Student("Ivan Petrov", "VM-21", "+79001111111"));
        studentRepository.save(new Student("Alexey Smirnov", "VM-21", "+79002222222"));
        studentRepository.save(new Student("Dmitry Ivanov", "VM-22", "+79003333333"));
        studentRepository.save(new Student("Sergey Kuznetsov", "VM-22", "+79004444444"));
        studentRepository.save(new Student("Andrey Volkov", "VM-23", "+79005555555"));
        studentRepository.save(new Student("Nikita Sokolov", "VM-23", "+79006666666"));
        studentRepository.save(new Student("Artem Morozov", "VM-24", "+79007777777"));
        studentRepository.save(new Student("Pavel Lebedev", "VM-24", "+79008888888"));
        studentRepository.save(new Student("Roman Fedorov", "VM-25", "+79009999999"));
        studentRepository.save(new Student("Kirill Orlov", "VM-25", "+79001010101"));
    }
}