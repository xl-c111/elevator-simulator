package com.fdmgroup.elevator.strategies;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.models.Elevator;

class SSTFAlgorithmTest {

    @Test
    void selectElevator_returnsClosestElevatorToSourceFloor() {
        Elevator far = new Elevator(1, 1, 10);
        far.setCurrentFloor(1);
        Elevator close = new Elevator(2, 1, 10);
        close.setCurrentFloor(6);

        Elevator selected = new SSTFAlgorithm().selectElevator(List.of(far, close), 7, 9, null);

        assertSame(close, selected);
    }

    @Test
    void selectElevator_withEmptyList_returnsNull() {
        Elevator selected = new SSTFAlgorithm().selectElevator(List.of(), 4, 9, null);

        assertNull(selected);
    }
}
