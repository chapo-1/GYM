package com.gym.crm;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SetupSmokeTest {
    private static final Logger log = LoggerFactory.getLogger(SetupSmokeTest.class);

    @Test
    void environmentIsReady() {
        log.info("Running on Java {}", Runtime.version());
        assertEquals(25, Runtime.version().feature());
    }
}