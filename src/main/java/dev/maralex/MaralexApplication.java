package dev.maralex;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MaralexApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaralexApplication.class, args);
    }
}
