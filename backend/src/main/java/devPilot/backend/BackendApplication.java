package devPilot.backend;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		loadDotEnv();
		SpringApplication.run(BackendApplication.class, args);
	}

	private static void loadDotEnv() {
		File[] candidateFiles = new File[] {
			new File(".env"),
			new File("backend/.env"),
			new File("../backend/.env")
		};

		for (File file : candidateFiles) {
			if (file.exists() && file.isFile()) {
				try {
					List<String> lines = Files.readAllLines(file.toPath());
					for (String rawLine : lines) {
						String line = rawLine.trim();
						if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) {
							continue;
						}
						int eqIdx = line.indexOf('=');
						String key = line.substring(0, eqIdx).trim();
						String val = line.substring(eqIdx + 1).trim();
						if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
							if (val.length() >= 2) {
								val = val.substring(1, val.length() - 1);
							}
						}
						// Only set if not already set in OS environment or system properties
						if (System.getProperty(key) == null && System.getenv(key) == null) {
							System.setProperty(key, val);
						}
					}
					break; // Found and loaded the first valid .env file
				} catch (Exception ignored) {
					// Fallback gracefully to system env or application.properties defaults
				}
			}
		}
	}

}

