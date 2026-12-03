package com.wayhome;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Entry point for the WayHome backend application.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class WayHomeApplication {

    public static void main(String[] args) {
        SpringApplication.run(WayHomeApplication.class, args);
    }
}
