package com.fdmgroup.elevator.strategies;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.models.Elevator;

class FCFSAlgorithmTest {

    @Test
    void selectElevator_returnsFirstIdleElevator() {
        Elevator moving = createMovingElevator(1, 1, 10, 8);
        Elevator idle = new Elevator(2, 1, 10);

        Elevator selected = new FCFSAlgorithm().selectElevator(List.of(moving, idle), 3, 7, null);

        assertSame(idle, selected);
    }

    @Test
    void selectElevator_whenNoIdleElevator_returnsFirstElevator() {
        Elevator first = createMovingElevator(1, 1, 10, 9);
        Elevator second = createMovingElevator(2, 1, 10, 8);

        Elevator selected = new FCFSAlgorithm().selectElevator(List.of(first, second), 3, 7, null);

        assertSame(first, selected);
    }

    private Elevator createMovingElevator(int id, int minFloor, int maxFloor, int destinationFloor) {
        Elevator elevator = new Elevator(id, minFloor, maxFloor);
        elevator.addInternalDestination(destinationFloor);
        return elevator;
    }
}
