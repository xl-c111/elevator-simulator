package com.fdmgroup.elevator.strategies;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.models.Elevator;

class LOOKAlgorithmTest {

    @Test
    void selectElevator_prefersElevatorAlreadyMovingTowardRequest() {
        Elevator movingTowardRequest = new Elevator(1, 1, 10);
        movingTowardRequest.setCurrentFloor(2);
        movingTowardRequest.addInternalDestination(9);

        Elevator idle = new Elevator(2, 1, 10);
        idle.setCurrentFloor(4);

        Elevator selected = new LOOKAlgorithm().selectElevator(
                List.of(movingTowardRequest, idle), 5, 8, null);

        assertSame(movingTowardRequest, selected);
    }

    @Test
    void selectElevator_whenNoDirectionalMatch_prefersIdleElevator() {
        Elevator movingAway = new Elevator(1, 1, 10);
        movingAway.setCurrentFloor(8);
        movingAway.addInternalDestination(2);

        Elevator idle = new Elevator(2, 1, 10);
        idle.setCurrentFloor(6);

        Elevator selected = new LOOKAlgorithm().selectElevator(List.of(movingAway, idle), 7, 9, null);

        assertSame(idle, selected);
    }
}
