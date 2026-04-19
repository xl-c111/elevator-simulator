package com.fdmgroup.elevator.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fdmgroup.elevator.config.Config;
import com.fdmgroup.elevator.models.Building;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.persistence.JacksonBuildingStateStore;

class ApplicationCoordinatorTest {

    private String previousHeadless;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        previousHeadless = System.getProperty("java.awt.headless");
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void tearDown() {
        if (previousHeadless == null) {
            System.clearProperty("java.awt.headless");
        } else {
            System.setProperty("java.awt.headless", previousHeadless);
        }
    }

    @Test
    void constructor_withoutRestoredBuilding_createsConfiguredRuntimeState() {
        Config config = new Config();

        ApplicationCoordinator coordinator = new ApplicationCoordinator(config, null);

        assertNotNull(coordinator.getBuilding());
        assertEquals(config.getNumOfElevators(), coordinator.getElevators().size());
        assertNotNull(coordinator.getMessages());
        assertNotNull(coordinator.getScheduler());
        assertNotNull(coordinator.getAutoController());
    }

    @Test
    void constructor_withRestoredBuilding_reusesProvidedBuildingAndElevators() {
        Config config = new Config();
        Building restoredBuilding = new Building(1, 10, 2);
        Elevator elevator1 = new Elevator(1, 1, 10);
        Elevator elevator2 = new Elevator(2, 1, 10);
        restoredBuilding.setElevators(List.of(elevator1, elevator2));

        ApplicationCoordinator coordinator = new ApplicationCoordinator(config, restoredBuilding);

        assertSame(restoredBuilding, coordinator.getBuilding());
        assertEquals(2, coordinator.getElevators().size());
        assertSame(elevator1, coordinator.getElevators().get(0));
        assertSame(elevator2, coordinator.getElevators().get(1));
    }

    @Test
    void shutdown_persistsPendingRequestsAndReturnsFalseWhenRepeated() throws Exception {
        Config config = new Config();
        Path stateFile = tempDir.resolve("coordinator-state.json");
        ApplicationCoordinator coordinator = new ApplicationCoordinator(config, null, stateFile.toString());

        coordinator.getMessages().postMessage(com.fdmgroup.elevator.enums.QueueType.INPUT, 0, 'F', "2:7");

        boolean firstShutdownResult = coordinator.shutdown();
        boolean secondShutdownResult = coordinator.shutdown();

        Building restored = new JacksonBuildingStateStore().load(stateFile.toString());
        assertTrue(firstShutdownResult);
        assertFalse(secondShutdownResult);
        assertEquals(List.of("2:7"), restored.getPendingRequests());
        assertEquals(config.getNumOfElevators(), restored.getElevators().size());
    }
}
