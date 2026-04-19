package com.fdmgroup.elevator.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.fdmgroup.elevator.models.Building;
import com.fdmgroup.elevator.models.Elevator;

/**
 * Integration tests for JacksonBuildingStateStore, covering real file-based
 * save/load behavior and missing-file error handling.
 */
class JacksonBuildingStateStoreIntegrationTest {

    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 10;
    private static final int NUMBER_OF_ELEVATORS = 2;

    // JUnit provides a temporary directory for file-based integration tests.
    @TempDir
    Path tempDir;

    private JacksonBuildingStateStore store;

    @BeforeEach
    void setUp() {
        store = new JacksonBuildingStateStore();
    }

    @Test
    void saveAndLoad_roundTripsPersistedBuildingState() throws Exception {
        Building building = new Building(MIN_FLOOR, MAX_FLOOR, NUMBER_OF_ELEVATORS);
        Elevator elevator1 = new Elevator(1, MIN_FLOOR, MAX_FLOOR);
        Elevator elevator2 = new Elevator(2, MIN_FLOOR, MAX_FLOOR);
        elevator1.setCurrentFloor(4);
        elevator2.setCurrentFloor(8);
        building.setElevators(List.of(elevator1, elevator2));
        building.setPendingRequests(List.of("2:7", "5:1"));

        Path stateFile = tempDir.resolve("building-state.json");

        store.save(building, stateFile.toString());
        Building restored = store.load(stateFile.toString());

        assertTrue(Files.exists(stateFile));
        assertNotNull(restored);
        assertEquals(MIN_FLOOR, restored.getMinFloor());
        assertEquals(MAX_FLOOR, restored.getMaxFloor());
        assertEquals(NUMBER_OF_ELEVATORS, restored.getNumberOfElevators());
        assertEquals(2, restored.getElevators().size());
        assertEquals(4, restored.getElevators().get(0).getCurrentFloor());
        assertEquals(8, restored.getElevators().get(1).getCurrentFloor());
        assertEquals(List.of("2:7", "5:1"), restored.getPendingRequests());
    }

    @Test
    void load_throwsIOExceptionWhenBackingFileDoesNotExist() {
        Path missingFile = tempDir.resolve("missing.json");

        assertThrows(IOException.class, () -> store.load(missingFile.toString()));
    }
}
