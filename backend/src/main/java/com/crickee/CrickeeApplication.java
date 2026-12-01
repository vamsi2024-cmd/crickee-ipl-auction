package com.crickee;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CrickeeApplication {

    public static void main(String[] args) {
        SpringApplication.run(CrickeeApplication.class, args);
    }
}
