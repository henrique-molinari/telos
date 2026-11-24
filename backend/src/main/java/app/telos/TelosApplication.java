package app.telos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TelosApplication {

    public static void main(String[] args) {
        SpringApplication.run(TelosApplication.class, args);
    }
}
