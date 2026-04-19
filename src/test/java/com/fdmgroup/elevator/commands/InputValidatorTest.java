package com.fdmgroup.elevator.commands;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.ElevatorType;

class InputValidatorTest {

    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 10;

    @Test
    void validate_basicMode_acceptsTwoPartRequest() {
        assertTrue(InputValidator.validate("1:8", MIN_FLOOR, MAX_FLOOR, ElevatorType.BASIC));
    }

    @Test
    void validate_basicMode_rejectsThreePartRequest() {
        assertFalse(InputValidator.validate("1:8:4", MIN_FLOOR, MAX_FLOOR, ElevatorType.BASIC));
    }

    @Test
    void validate_enhancedMode_acceptsTwoPartRequest() {
        assertTrue(InputValidator.validate("1:8", MIN_FLOOR, MAX_FLOOR, ElevatorType.ENHANCED));
    }

    @Test
    void validate_enhancedMode_acceptsPassengerCountAboveFloorRange() {
        assertTrue(InputValidator.validate("1:8:12", MIN_FLOOR, MAX_FLOOR, ElevatorType.ENHANCED));
    }

    @Test
    void validate_enhancedMode_rejectsOutOfRangeSourceFloor() {
        assertFalse(InputValidator.validate("0:8:12", MIN_FLOOR, MAX_FLOOR, ElevatorType.ENHANCED));
    }

    @Test
    void validate_enhancedMode_rejectsOutOfRangeDestinationFloor() {
        assertFalse(InputValidator.validate("1:11:12", MIN_FLOOR, MAX_FLOOR, ElevatorType.ENHANCED));
    }
}
