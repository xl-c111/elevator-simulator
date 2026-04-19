package com.fdmgroup.elevator.persistence;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.File;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fdmgroup.elevator.models.Building;

/**
 * Unit tests for JacksonBuildingStateStore, including default construction and
 * delegated save/load interactions with ObjectMapper.
 */
class JacksonBuildingStateStoreTest {

    @Mock
    private ObjectMapper mapper;

    private JacksonBuildingStateStore store;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        store = new JacksonBuildingStateStore(mapper);
    }

    @Test
    void defaultConstructor_createsStoreInstance() {
        JacksonBuildingStateStore defaultStore = new JacksonBuildingStateStore();

        assertNotNull(defaultStore);
    }

    @Test
    void save_delegatesToObjectMapperWithFileAndBuilding() throws Exception {
        Building building = new Building(1, 10, 2);

        store.save(building, "state.json");

        verify(mapper).writeValue(any(File.class), eq(building));
    }

    @Test
    void load_delegatesToObjectMapperWithFileAndBuildingType() throws Exception {
        Building building = new Building(1, 10, 2);
        when(mapper.readValue(any(File.class), eq(Building.class))).thenReturn(building);

        Building loaded = store.load("state.json");

        assertSame(building, loaded);
        verify(mapper).readValue(any(File.class), eq(Building.class));
    }
}
