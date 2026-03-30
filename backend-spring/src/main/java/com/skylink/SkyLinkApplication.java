package com.skylink;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SkyLinkApplication {

    public static void main(String[] args) {
        // Only attempt to load .env.local if it exists
        try {
            Dotenv dotenv = Dotenv.configure()
                    .directory("../") // Look in the root OOSE directory
                    .filename(".env.local")
                    .ignoreIfMissing()
                    .load();
            
            dotenv.entries().forEach(entry -> {
                if (System.getProperty(entry.getKey()) == null) {
                    System.setProperty(entry.getKey(), entry.getValue());
                }
            });
        } catch (Exception e) {
            System.err.println("Could not load .env.local file. Falling back to system environment variables.");
        }

        SpringApplication.run(SkyLinkApplication.class, args);
    }

}
