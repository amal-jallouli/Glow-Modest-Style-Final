package tn.iit.glow.challenges;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GlowChallengesApplication {
    public static void main(String[] args) {
        SpringApplication.run(GlowChallengesApplication.class, args);
    }
}
