package cm.sji.delibera;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DeliberaApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeliberaApiApplication.class, args);
    }
}
