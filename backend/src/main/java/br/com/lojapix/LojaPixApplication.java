package br.com.lojapix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LojaPixApplication {
    public static void main(String[] args) {
        SpringApplication.run(LojaPixApplication.class, args);
    }
}
