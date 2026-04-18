package talenttrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SpringBootApplication
@EnableJpaAuditing
public class TalenttrackerApplication {
	private static final Logger logger = LoggerFactory.getLogger(TalenttrackerApplication.class);

	public static void main(String[] args) {
		logger.info("▶ ═══════════════════════════════════════════════════════════");
		logger.info("▶ Starting TalentTrack Application");
		logger.info("▶ ═══════════════════════════════════════════════════════════");
		SpringApplication.run(TalenttrackerApplication.class, args);
		logger.info("✓ ═══════════════════════════════════════════════════════════");
		logger.info("✓ TalentTrack Application Started Successfully!");
		logger.info("✓ Server running on http://localhost:8081");
		logger.info("✓ Swagger UI: http://localhost:8081/swagger-ui.html");
		logger.info("✓ ═══════════════════════════════════════════════════════════");
	}

}
