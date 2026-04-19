package com.fdmgroup.elevator.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import com.fdmgroup.elevator.models.Building;

class BuildingStateServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoad_delegateToInjectedStore() throws Exception {
        BuildingStateStore store = Mockito.mock(BuildingStateStore.class);
        BuildingStateService service = new BuildingStateService(store);
        Building building = new Building(1, 10, 2);

        when(store.load("state.json")).thenReturn(building);

        service.save(building, "state.json");
        Building loaded = service.load("state.json");

        verify(store).save(building, "state.json");
        verify(store).load("state.json");
        assertSame(building, loaded);
    }

    @Test
    void staticSaveAndLoad_useDefaultStore() throws Exception {
        Building building = new Building(1, 10, 2);
        Path file = tempDir.resolve("building-state.json");

        BuildingStateService.saveBuilding(building, file.toString());
        Building restored = BuildingStateService.loadBuilding(file.toString());

        assertEquals(1, restored.getMinFloor());
        assertEquals(10, restored.getMaxFloor());
        assertEquals(2, restored.getNumberOfElevators());
    }
}
