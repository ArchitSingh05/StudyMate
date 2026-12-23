package study;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts Spring Boot, which finds the controllers and services under study. */
@SpringBootApplication
public class StudyMate {
    public static void main(String[] args) {
        SpringApplication.run(StudyMate.class, args);
    }
}
