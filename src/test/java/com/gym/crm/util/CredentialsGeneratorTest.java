package com.gym.crm.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CredentialsGeneratorTest {

    private CredentialsGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new CredentialsGenerator();
    }

    @Test
    void generateUsernameReturnsFirstDotLastWhenUnique() {
        String username = generator.generateUsername("John", "Smith", name -> false);

        assertEquals("John.Smith", username);
    }

    @Test
    void generateUsernameTrimsLeadingAndTrailingSpaces() {
        String username = generator.generateUsername("  John ", " Smith  ", name -> false);

        assertEquals("John.Smith", username);
    }

    @Test
    void generateUsernameAppendsSerialSuffixOnSingleCollision() {
        Set<String> existing = Set.of("John.Smith");

        String username = generator.generateUsername("John", "Smith", existing::contains);

        assertEquals("John.Smith1", username);
    }

    @Test
    void generateUsernameIncrementsSuffixPastMultipleCollisions() {
        Set<String> existing = Set.of("John.Smith", "John.Smith1", "John.Smith2");

        String username = generator.generateUsername("John", "Smith", existing::contains);

        assertEquals("John.Smith3", username);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void generateUsernameRejectsBlankFirstName(String invalidFirstName) {
        assertThrows(IllegalArgumentException.class,
                () -> generator.generateUsername(invalidFirstName, "Smith", name -> false));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n"})
    void generateUsernameRejectsBlankLastName(String invalidLastName) {
        assertThrows(IllegalArgumentException.class,
                () -> generator.generateUsername("John", invalidLastName, name -> false));
    }

    @Test
    void generateUsernameRejectsNullPredicate() {
        assertThrows(NullPointerException.class,
                () -> generator.generateUsername("John", "Smith", null));
    }

    @Test
    void generatePasswordProducesTenPrintableCharactersAndVaries() {
        Set<String> generated = new HashSet<>();

        for (int i = 0; i < 20; i++) {
            String password = generator.generatePassword();
            assertNotNull(password);
            assertEquals(CredentialsGenerator.PASSWORD_LENGTH, password.length());
            for (char c : password.toCharArray()) {
                assertTrue(c >= 33 && c <= 126, "Expected printable non-whitespace ASCII, got: " + (int) c);
            }
            generated.add(password);
        }

        assertTrue(generated.size() > 1, "Passwords should be randomly generated");
    }

    @Test
    void constructorSupportsCustomSecureRandomAndRejectsNull() {
        assertThrows(NullPointerException.class, () -> new CredentialsGenerator(null));

        SecureRandom fixedZeroRandom = new SecureRandom() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
        CredentialsGenerator deterministic = new CredentialsGenerator(fixedZeroRandom);

        String p1 = deterministic.generatePassword();
        String p2 = deterministic.generatePassword();

        assertEquals(CredentialsGenerator.PASSWORD_LENGTH, p1.length());
        assertEquals(p1, p2);
    }
}