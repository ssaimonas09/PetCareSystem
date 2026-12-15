package coursework.petcareapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EntityScan("coursework.petcaresystem.model")
public class PetCareApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(PetCareApiApplication.class, args);
    }
}
