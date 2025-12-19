package com.example.booksearch.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.booksearch.service.UserService;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initData(UserService userService) {
        return args -> {
            try {
                if (!userService.existsByUsername("admin")) {
                    userService.createAdmin("admin", "admin@booksearch.com", "admin123");
                    System.out.println("Администратор создан: admin / admin123");
                } else {
                    System.out.println("ℹАдминистратор уже существует");
                }
            } catch (Exception e) {
                System.out.println("Не удалось создать администратора: " + e.getMessage());
            }

            try {
                if (!userService.existsByUsername("user")) {
                    userService.registerUser("user", "user@booksearch.com", "password");
                    System.out.println(" Тестовый пользователь создан: user / password");
                } else {
                    System.out.println("ℹ Тестовый пользователь уже существует");
                }
            } catch (Exception e) {
                System.out.println(" Не удалось создать тестового пользователя: " + e.getMessage());
            }
        };
    }
}