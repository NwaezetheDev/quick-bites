package com.quickbites;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class QuickBitesApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuickBitesApplication.class, args);
    }
}
