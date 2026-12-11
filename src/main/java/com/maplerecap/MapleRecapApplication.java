package com.maplerecap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MapleRecapApplication {

    public static void main(String[] args) {
        SpringApplication.run(MapleRecapApplication.class, args);
    }
}
