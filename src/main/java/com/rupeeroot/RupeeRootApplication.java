package com.rupeeroot;

import com.rupeeroot.config.CorsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(CorsProperties.class)
public class RupeeRootApplication {

    public static void main(String[] args) {
        SpringApplication.run(RupeeRootApplication.class, args);
    }
}
