package devPilot.backend.config;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.codec.Hex;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;

@Configuration
public class CryptoConfig {

    @Bean
    TextEncryptor tokenEncryptor(
            @Value("${app.token-encryptor-password:devpilot-local-encrypt-key-change-me}") String password,
            @Value("${app.token-encryptor-salt:deadbeefcafebabe}") String salt) {
        String validHexSalt = ensureHex(salt);
        return Encryptors.text(password, validHexSalt);
    }

    private String ensureHex(String input) {
        if (input != null && input.matches("^[0-9a-fA-F]+$") && input.length() % 2 == 0) {
            return input;
        }
        if (input != null && !input.isBlank()) {
            return new String(Hex.encode(input.getBytes(StandardCharsets.UTF_8)));
        }
        return "deadbeefcafebabe";
    }
}

