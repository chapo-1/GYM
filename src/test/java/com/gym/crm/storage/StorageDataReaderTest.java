package com.gym.crm.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StorageDataReaderTest {

    private static final String VALID_USERS = """
            "trainees": [
              {"id": 1, "user": {"id": 1, "firstName": "A", "lastName": "B", "username": "A.B", "password": "Password01", "active": true}}
            ],
            "trainers": [
              {"id": 1, "specialization": {"id": 1, "trainingTypeName": "yoga"},
               "user": {"id": 2, "firstName": "C", "lastName": "D", "username": "C.D", "password": "Password02", "active": true}}
            ],
            """;

    private StorageDataReader reader;

    @BeforeEach
    void setUp() {
        reader = new StorageDataReader();
    }

    @Test
    void readLoadsValidBundledSeedFile() {
        InitialStorageData data = reader.read(new ClassPathResource("data/init-data.json"));

        assertEquals(2, data.trainees().size());
        assertEquals(2, data.trainers().size());
        assertEquals(2, data.trainings().size());
    }

    @Test
    void initialStorageDataDefaultsNullListsToEmptyUnmodifiableLists() {
        InitialStorageData data = new InitialStorageData(null, null, null);

        assertTrue(data.trainees().isEmpty());
        assertTrue(data.trainers().isEmpty());
        assertTrue(data.trainings().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> data.trainees().add(null));
    }

    @Test
    void readThrowsWhenResourceIsNullOrMissing() {
        assertThrows(StorageInitializationException.class, () -> reader.read(null));
        assertThrows(StorageInitializationException.class,
                () -> reader.read(new ClassPathResource("data/does-not-exist.json")));
    }

    @Test
    void readThrowsWhenResourceStreamFailsWithIoException() throws IOException {
        Resource broken = mock(Resource.class);
        when(broken.exists()).thenReturn(true);
        when(broken.getDescription()).thenReturn("broken resource");
        when(broken.getInputStream()).thenThrow(new IOException("disk read error"));

        StorageInitializationException ex =
                assertThrows(StorageInitializationException.class, () -> reader.read(broken));
        assertInstanceOf(IOException.class, ex.getCause());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPayloads")
    void readRejectsInvalidPayload(String scenario, String json, String expectedMessageFragment) {
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));

        StorageInitializationException ex =
                assertThrows(StorageInitializationException.class, () -> reader.read(resource));

        assertTrue(ex.getMessage().contains(expectedMessageFragment),
                "Expected message containing '" + expectedMessageFragment + "' but was: " + ex.getMessage());
    }

    private static Stream<Arguments> invalidPayloads() {
        return Stream.of(
                Arguments.of("malformed JSON", "{ invalid json", "Failed to parse initialization file"),
                Arguments.of("literal null JSON", "null", "Initialization file is empty"),
                Arguments.of("trainee missing id",
                        """
                        {"trainees": [{"user": {"firstName": "A", "lastName": "B", "username": "A.B", "password": "Password01", "active": true}}]}
                        """,
                        "missing trainee or id"),
                Arguments.of("duplicate trainee id",
                        """
                        {"trainees": [
                          {"id": 1, "user": {"firstName": "A", "lastName": "B", "username": "A.B", "password": "Password01", "active": true}},
                          {"id": 1, "user": {"firstName": "C", "lastName": "D", "username": "C.D", "password": "Password02", "active": true}}
                        ]}
                        """,
                        "Duplicate trainee id"),
                Arguments.of("trainee missing user",
                        """
                        {"trainees": [{"id": 1}]}
                        """,
                        "Missing user for trainee id=1"),
                Arguments.of("trainee blank password",
                        """
                        {"trainees": [{"id": 1, "user": {"firstName": "A", "lastName": "B", "username": "A.B", "password": "  ", "active": true}}]}
                        """,
                        "Malformed user fields"),
                Arguments.of("duplicate username across trainee and trainer",
                        """
                        {
                          "trainees": [{"id": 1, "user": {"firstName": "John", "lastName": "Smith", "username": "John.Smith", "password": "Password01", "active": true}}],
                          "trainers": [{"id": 1, "specialization": {"trainingTypeName": "yoga"},
                                        "user": {"firstName": "John", "lastName": "Smith", "username": "John.Smith", "password": "Password02", "active": true}}]
                        }
                        """,
                        "Duplicate username"),
                Arguments.of("trainer missing id",
                        """
                        {"trainers": [{"specialization": {"trainingTypeName": "yoga"},
                                       "user": {"firstName": "A", "lastName": "B", "username": "A.B", "password": "Password01", "active": true}}]}
                        """,
                        "missing trainer or id"),
                Arguments.of("duplicate trainer id",
                        """
                        {"trainers": [
                          {"id": 1, "specialization": {"trainingTypeName": "yoga"},
                           "user": {"firstName": "A", "lastName": "B", "username": "A.B", "password": "Password01", "active": true}},
                          {"id": 1, "specialization": {"trainingTypeName": "yoga"},
                           "user": {"firstName": "C", "lastName": "D", "username": "C.D", "password": "Password02", "active": true}}
                        ]}
                        """,
                        "Duplicate trainer id"),
                Arguments.of("trainer missing specialization",
                        """
                        {"trainers": [{"id": 1, "user": {"firstName": "A", "lastName": "B", "username": "A.B", "password": "Password01", "active": true}}]}
                        """,
                        "Missing or blank trainingType"),
                Arguments.of("case-insensitive duplicate username across trainee and trainer",
                        """
                        {
                          "trainees": [{"id": 1, "user": {"firstName": "John", "lastName": "Smith", "username": "John.Smith", "password": "Password01", "active": true}}],
                          "trainers": [{"id": 1, "specialization": {"trainingTypeName": "yoga"},
                                        "user": {"firstName": "john", "lastName": "smith", "username": "john.smith", "password": "Password02", "active": true}}]
                        }
                        """,
                        "Duplicate username"),
                Arguments.of("training missing id",
                        "{" + VALID_USERS + """
                        "trainings": [{"traineeId": 1, "trainerId": 1, "trainingName": "T", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-01", "trainingDuration": 30}]
                        }""",
                        "missing training or id"),
                Arguments.of("duplicate training id",
                        "{" + VALID_USERS + """
                        "trainings": [
                          {"id": 1, "traineeId": 1, "trainerId": 1, "trainingName": "T1", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-01", "trainingDuration": 30},
                          {"id": 1, "traineeId": 1, "trainerId": 1, "trainingName": "T2", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-02", "trainingDuration": 30}
                        ]}""",
                        "Duplicate training id"),
                Arguments.of("training unknown traineeId",
                        "{" + VALID_USERS + """
                        "trainings": [{"id": 1, "traineeId": 99, "trainerId": 1, "trainingName": "T", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-01", "trainingDuration": 30}]
                        }""",
                        "unknown traineeId=99"),
                Arguments.of("training unknown trainerId",
                        "{" + VALID_USERS + """
                        "trainings": [{"id": 1, "traineeId": 1, "trainerId": 99, "trainingName": "T", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-01", "trainingDuration": 30}]
                        }""",
                        "unknown trainerId=99"),
                Arguments.of("training blank name",
                        "{" + VALID_USERS + """
                        "trainings": [{"id": 1, "traineeId": 1, "trainerId": 1, "trainingName": " ", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-01", "trainingDuration": 30}]
                        }""",
                        "blank trainingName"),
                Arguments.of("training missing date",
                        "{" + VALID_USERS + """
                        "trainings": [{"id": 1, "traineeId": 1, "trainerId": 1, "trainingName": "T", "trainingType": {"trainingTypeName": "yoga"}, "trainingDuration": 30}]
                        }""",
                        "null trainingDate"),
                Arguments.of("training non-positive duration",
                        "{" + VALID_USERS + """
                        "trainings": [{"id": 1, "traineeId": 1, "trainerId": 1, "trainingName": "T", "trainingType": {"trainingTypeName": "yoga"}, "trainingDate": "2026-01-01", "trainingDuration": 0}]
                        }""",
                        "positive trainingDuration")
        );
    }
}