package com.example.gameon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class GameOnApplication {
    public static void main(String[] args) {
        SpringApplication.run(GameOnApplication.class, args);
    }
}
