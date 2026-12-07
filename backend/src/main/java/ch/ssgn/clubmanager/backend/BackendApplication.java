package ch.ssgn.clubmanager.backend;

import ch.ssgn.clubmanager.backend.logging.DatabaseAppender;
import ch.ssgn.clubmanager.backend.repository.LogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The Main class of the backend application. Starts the Spring Boot application.
 */
@EnableAsync
@EnableScheduling
@SpringBootApplication
public class BackendApplication implements CommandLineRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(BackendApplication.class);

    private final LogRepository logRepository; // ← inject here

    public BackendApplication(LogRepository logRepository) {
        this.logRepository = logRepository;
    }

    /**
     * Starts the Spring Boot application.
     *
     * @param args The command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }

    /**
     * This method is called after the Spring Boot application has been started.
     *
     * @param args The command line arguments
     * @throws Exception If an error occurs
     */
    @Override
    public void run(String... args) throws Exception {
        DatabaseAppender.setLogRepository(logRepository);
        LOGGER.info("BackendApplication started");
    }
}
