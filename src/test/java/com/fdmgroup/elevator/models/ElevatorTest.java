package com.fdmgroup.elevator.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.State;

/**
 * Unit tests for the Elevator domain model, including constructor defaults,
 * getter/setter behavior, request handling, movement/state transitions, and
 * restored route state.
 */
class ElevatorTest {

    private static final int ELEVATOR_ID = 1;
    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 10;

    private Elevator elevator;

    @BeforeEach
    void setUp() {
        elevator = createElevator();
    }

    @Test
    void constructor_setsDefaultValues() {
        assertEquals(ELEVATOR_ID, elevator.getId());
        assertEquals(MIN_FLOOR, elevator.getMinFloor());
        assertEquals(MAX_FLOOR, elevator.getMaxFloor());
        assertEquals(MIN_FLOOR, elevator.getCurrentFloor());
        assertEquals(State.IDLE, elevator.getState());
        assertTrue(elevator.isGoingUp());
        assertFalse(elevator.isMoving());
        assertEquals(0, elevator.getPeople());
        assertEquals("Idle", elevator.getCommand());
    }

    @Test
    void addExternalRequest_rejectsSameSourceAndDestination() {
        assertFalse(elevator.addExternalRequest(3, 3));
        assertFalse(elevator.hasPendingWork());
        assertEquals(0, elevator.getPendingStopCount());
    }

    @Test
    void addExternalRequest_throwsWhenSourceOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> elevator.addExternalRequest(0, 5));
    }

    @Test
    void addExternalRequest_throwsWhenDestinationOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> elevator.addExternalRequest(2, 11));
    }

    @Test
    void addExternalRequest_throwsWhenPassengerCountIsNegative() {
        assertThrows(IllegalArgumentException.class, () -> elevator.addExternalRequest(2, 5, -1));
    }

    @Test
    void addExternalRequest_withoutPassengerCount_queuesAndStartsMoving() {
        assertTrue(elevator.addExternalRequest(2, 6));
        assertTrue(elevator.hasPendingWork());
        assertEquals(1, elevator.getPendingStopCount());
        assertEquals(State.MOVING, elevator.getState());
    }

    @Test
    void addInternalDestination_queuesAndStartsMoving() {
        assertTrue(elevator.addInternalDestination(5));
        assertTrue(elevator.hasPendingWork());
        assertEquals(1, elevator.getPendingStopCount());
        assertEquals(State.MOVING, elevator.getState());
    }

    @Test
    void addInternalDestination_throwsWhenOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> elevator.addInternalDestination(100));
    }

    @Test
    void stepOneFloor_marksIdleWhenNoPendingStops() {
        elevator.markMoving();

        elevator.stepOneFloor();

        assertEquals(State.IDLE, elevator.getState());
        assertFalse(elevator.isMoving());
    }

    @Test
    void stepOneFloor_marksStoppingWhenCurrentFloorIsStop() {
        elevator.addInternalDestination(1);

        elevator.stepOneFloor();

        assertEquals(State.STOPPING, elevator.getState());
        assertTrue(elevator.shouldStopAtCurrentFloor());
    }

    @Test
    void stepOneFloor_movesUpWhenUpperStopExists() {
        elevator.addInternalDestination(4);

        elevator.stepOneFloor();

        assertEquals(2, elevator.getCurrentFloor());
        assertEquals(State.MOVING, elevator.getState());
        assertTrue(elevator.isGoingUp());
    }

    @Test
    void stepOneFloor_movesDownWhenLowerStopIsCloser() {
        elevator.setCurrentFloor(6);
        elevator.addInternalDestination(9);
        elevator.addInternalDestination(5);

        elevator.stepOneFloor();

        assertEquals(5, elevator.getCurrentFloor());
        assertFalse(elevator.isGoingUp());
    }

    @Test
    void stepOneFloor_prefersUpWhenDistancesAreEqual() {
        elevator.setCurrentFloor(5);
        elevator.addInternalDestination(3);
        elevator.addInternalDestination(7);

        elevator.stepOneFloor();

        assertEquals(6, elevator.getCurrentFloor());
        assertTrue(elevator.isGoingUp());
    }

    @Test
    void consumeStopAtCurrentFloor_releasesDeferredDestination() {
        elevator.setCurrentFloor(1);
        elevator.addExternalRequest(9, 4);

        for (int floor = 2; floor <= 9; floor++) {
            elevator.stepOneFloor();
            assertEquals(floor, elevator.getCurrentFloor());
        }

        // Need one more cycle to transition from MOVING at floor 9 to STOPPING at floor 9
        elevator.stepOneFloor();
        assertEquals(State.STOPPING, elevator.getState());

        elevator.consumeStopAtCurrentFloor();

        assertTrue(elevator.hasPendingWork());
        assertEquals(1, elevator.getPendingStopCount());
        assertFalse(elevator.isGoingUp());
        assertFalse(elevator.shouldStopAtCurrentFloor());
    }

    @Test
    void consumeStopAtCurrentFloor_marksIdleWhenQueueBecomesEmpty() {
        elevator.addInternalDestination(1);
        elevator.markStopping();

        elevator.consumeStopAtCurrentFloor();

        assertFalse(elevator.hasPendingWork());
        assertEquals(State.IDLE, elevator.getState());
    }

    @Test
    void markMethods_updateState() {
        elevator.markMoving();
        assertEquals(State.MOVING, elevator.getState());

        elevator.markStopping();
        assertEquals(State.STOPPING, elevator.getState());

        elevator.markIdle();
        assertEquals(State.IDLE, elevator.getState());
    }

    @Test
    void nextTargetQueue_behavesAsFifo() {
        elevator.setNextTarget(6);
        elevator.setNextTarget(8);

        assertEquals(6, elevator.pollNextTarget());
        assertEquals(8, elevator.pollNextTarget());
        assertNull(elevator.pollNextTarget());
    }

    @Test
    void assignmentReservation_marksElevatorUnavailableUntilConsumed() {
        assertTrue(elevator.isIdleForAssignment());

        elevator.reserveAssignment();

        assertFalse(elevator.isIdleForAssignment());
        assertEquals(1, elevator.getPendingAssignmentCount());

        elevator.consumeReservedAssignment();

        assertTrue(elevator.isIdleForAssignment());
        assertEquals(0, elevator.getPendingAssignmentCount());
    }

    @Test
    void consumeReservedAssignment_keepsCountAtZeroWhenNothingIsReserved() {
        elevator.consumeReservedAssignment();

        assertEquals(0, elevator.getPendingAssignmentCount());
        assertTrue(elevator.isIdleForAssignment());
    }

    @Test
    void setNextTarget_throwsWhenOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> elevator.setNextTarget(0));
    }

    @Test
    void setCurrentFloor_throwsWhenOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> elevator.setCurrentFloor(11));
    }

    @Test
    void setCurrentFloor_updatesFloorWhenValid() {
        elevator.setCurrentFloor(8);

        assertEquals(8, elevator.getCurrentFloor());
    }

    @Test
    void addInternalDestination_updatesDirectionUsedByCommand() {
        elevator.setCurrentFloor(5);
        elevator.addInternalDestination(3);

        assertEquals("Moving Down", elevator.getCommand());

        elevator.markIdle();
        assertEquals("Idle", elevator.getCommand());
    }

    @Test
    void getCommand_returnsStoppingText() {
        elevator.setCurrentFloor(7);
        elevator.markStopping();

        assertEquals("Stopping at 7", elevator.getCommand());
    }

    @Test
    void jsonCreator_restoresCopiesAndActivatesPendingWorkWhenStateIsNull() {
        TreeSet<Integer> pendingStops = new TreeSet<>(Set.of(3));
        ArrayDeque<Integer> assignedDestinations = new ArrayDeque<>(List.of(8));
        Set<Integer> pendingPickups = new HashSet<>(Set.of(3));
        Map<Integer, Deque<Integer>> pickupDestinations = Map.of(3, new ArrayDeque<>(List.of(8)));
        Map<Integer, Deque<Integer>> pickupCapacities = Map.of(3, new ArrayDeque<>(List.of(2)));
        Map<Integer, Integer> dropoffCounts = Map.of(9, 1);

        Elevator elevator = new Elevator(1, 1, 10, 2, null, 4, true, pendingStops, assignedDestinations,
                pendingPickups, pickupDestinations, pickupCapacities, dropoffCounts);

        pendingStops.clear();
        assignedDestinations.clear();
        pendingPickups.clear();
        pickupDestinations.get(3).clear();
        pickupCapacities.get(3).clear();

        assertEquals(2, elevator.getCurrentFloor());
        assertEquals(State.MOVING, elevator.getState());
        assertTrue(elevator.isMoving());
        assertTrue(elevator.isGoingUp());
        assertEquals(4, elevator.getPeople());
        assertEquals(new TreeSet<>(Set.of(3)), elevator.getPendingStops());
        assertEquals(8, elevator.getAssignedDestinations().peekFirst());
        assertEquals(Set.of(3), elevator.getPendingPickups());
        assertEquals(8, elevator.getPickupDestinations().get(3).peekFirst());
        assertEquals(2, elevator.getPickupCapacities().get(3).peekFirst());
        assertEquals(Map.of(9, 1), elevator.getDropoffCounts());
    }

    @Test
    void jsonCreator_keepsIdleStateWhenNoPendingWorkExists() {
        Elevator elevator = new Elevator(1, 1, 10, 4, null, 1, false, null, null, null, null, null, null);

        assertEquals(State.IDLE, elevator.getState());
        assertFalse(elevator.isMoving());
        assertFalse(elevator.hasPendingWork());
        assertFalse(elevator.isGoingUp());
    }

    @Test
    void jsonCreator_preservesNonIdleStateWhenPendingWorkExists() {
        Elevator elevator = new Elevator(1, 1, 10, 4, State.STOPPING, 1, false, new TreeSet<>(Set.of(4)), null, null,
                null, null, null);

        assertEquals(State.STOPPING, elevator.getState());
        assertFalse(elevator.isMoving());
        assertTrue(elevator.hasPendingWork());
        assertTrue(elevator.shouldStopAtCurrentFloor());
        assertFalse(elevator.isGoingUp());
    }

    @Test
    void consumeStopAtCurrentFloor_handlesMissingDestinationBucket() {
        Set<Integer> pendingPickups = new HashSet<>();
        pendingPickups.add(5);
        Elevator elevator = new Elevator(1, 1, 10, 5, State.STOPPING, 0, true, new TreeSet<>(Set.of(5)),
                new ArrayDeque<>(), pendingPickups, Map.of(), Map.of(), Map.of());

        elevator.consumeStopAtCurrentFloor();

        assertFalse(elevator.hasPendingWork());
        assertEquals(State.IDLE, elevator.getState());
    }

    private Elevator createElevator() {
        return new Elevator(ELEVATOR_ID, MIN_FLOOR, MAX_FLOOR);
    }
}
