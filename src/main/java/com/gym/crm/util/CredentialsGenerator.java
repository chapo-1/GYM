package com.gym.crm.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.function.Predicate;

@Slf4j
@Component
public class CredentialsGenerator {

    public static final int PASSWORD_LENGTH = 10;
    private static final int PRINTABLE_ASCII_START = 33; // '!'
    private static final int PRINTABLE_ASCII_RANGE = 94; // ASCII '!' (33) to '~' (126)

    private final SecureRandom secureRandom;

    public CredentialsGenerator() {
        this(new SecureRandom());
    }

    public CredentialsGenerator(SecureRandom secureRandom) {
        this.secureRandom = Objects.requireNonNull(secureRandom, "secureRandom must not be null");
    }

    public String generateUsername(String firstName, String lastName, Predicate<String> usernameExists) {
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("First name must not be blank");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Last name must not be blank");
        }
        Objects.requireNonNull(usernameExists, "usernameExists predicate must not be null");

        String baseUsername = firstName.trim() + "." + lastName.trim();
        if (!usernameExists.test(baseUsername)) {
            log.debug("Generated username '{}' without collision suffix", baseUsername);
            return baseUsername;
        }

        int suffix = 1;
        while (usernameExists.test(baseUsername + suffix)) {
            suffix++;
        }
        String uniqueUsername = baseUsername + suffix;
        log.debug("Username '{}' already existed; generated '{}' with serial suffix", baseUsername, uniqueUsername);
        return uniqueUsername;
    }

    public String generatePassword() {
        StringBuilder password = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            char c = (char) (PRINTABLE_ASCII_START + secureRandom.nextInt(PRINTABLE_ASCII_RANGE));
            password.append(c);
        }
        log.debug("Generated random {}-character password", PASSWORD_LENGTH);
        return password.toString();
    }
}