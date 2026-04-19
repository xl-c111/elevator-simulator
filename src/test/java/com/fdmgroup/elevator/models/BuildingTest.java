package com.fdmgroup.elevator.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

class BuildingTest {

    @Test
    void constructor_setsCoreBuildingFields() {
        Building building = new Building(1, 12, 3);

        assertEquals(1, building.getMinFloor());
        assertEquals(12, building.getMaxFloor());
        assertEquals(3, building.getNumberOfElevators());
    }

    @Test
    void jsonConstructor_andSetters_preserveRestoredState() {
        Elevator elevator = new Elevator(1, 1, 10);
        List<Elevator> elevators = List.of(elevator);
        List<String> requests = List.of("2:7", "3:9:4");

        Building building = new Building(1, 10, 1, elevators, requests);

        assertSame(elevators, building.getElevators());
        assertSame(requests, building.getPendingRequests());

        List<String> newRequests = List.of("5:1");
        building.setPendingRequests(newRequests);
        building.setElevators(elevators);

        assertSame(elevators, building.getElevators());
        assertSame(newRequests, building.getPendingRequests());
    }
}
