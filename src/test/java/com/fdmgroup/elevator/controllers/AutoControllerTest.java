package com.fdmgroup.elevator.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fdmgroup.elevator.config.Config;
import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.messaging.Messages;

class AutoControllerTest {

    @TempDir
    Path tempDir;

    @Test
    void start_withFixedSourceAndDestination_postsRequests() throws Exception {
        Messages messages = new Messages();
        AutoController controller = new AutoController(messages, createConfig());

        controller.start(2, 7, 10L);
        waitForCondition(() -> messages.getEventSize(QueueType.INPUT) > 0, 1000);
        controller.stop();

        String request = messages.getMessage(QueueType.INPUT, 0, 'F', true);
        String[] parts = request.split(":");

        assertEquals(3, parts.length);
        assertEquals("2", parts[0]);
        assertEquals("7", parts[1]);
        assertTrue(Integer.parseInt(parts[2]) > 0);
    }

    @Test
    void start_withInvalidParameters_doesNotPostRequests() throws Exception {
        Messages messages = new Messages();
        AutoController controller = new AutoController(messages, createConfig());

        controller.start(4, 4, 10L);
        Thread.sleep(100);
        controller.stop();

        assertEquals(0, messages.getEventSize(QueueType.INPUT));
    }

    private Config createConfig() throws Exception {
        Path configFile = tempDir.resolve("auto.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "minFloor=1",
                "maxFloor=10",
                "numOfElevators=2",
                "auto.interval=50"));
        return new Config(configFile.toString());
    }

    private void waitForCondition(Check check, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() <= deadline) {
            if (check.evaluate()) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out waiting for auto-generated request");
    }

    @FunctionalInterface
    private interface Check {
        boolean evaluate() throws Exception;
    }
}
