package com.fdmgroup.elevator.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Unit tests for ElevatorOutputPublisher, covering snapshot publication and
 * queued/info output messages.
 */
class ElevatorOutputPublisherTest {

    private static final int ELEVATOR_ID = 1;
    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 10;

    private Messages messages;
    private ElevatorOutputPublisher publisher;

    @BeforeEach
    void setUp() {
        messages = new Messages();
        publisher = new ElevatorOutputPublisher(messages);
    }

    @Test
    void publishSnapshot_publishesMovingUpStateAndDirection() {
        Elevator elevator = createElevator(ELEVATOR_ID);
        elevator.addInternalDestination(5);

        publisher.publishSnapshot(elevator);

        assertSnapshot(messages, elevator.getId(), "1", "Moving Up", "0",
                String.valueOf(elevator.getState().ordinal()), "Up");
    }

    @Test
    void publishSnapshot_publishesMovingDownStateAndDirection() {
        Elevator elevator = createElevator(ELEVATOR_ID);
        elevator.setCurrentFloor(5);
        elevator.addInternalDestination(2);

        publisher.publishSnapshot(elevator);

        assertSnapshot(messages, elevator.getId(), "5", "Moving Down", "0",
                String.valueOf(elevator.getState().ordinal()), "Down");
    }

    @Test
    void publishSnapshot_publishesStoppingStateAndDirection() {
        Elevator elevator = createElevator(ELEVATOR_ID);
        elevator.setCurrentFloor(7);
        elevator.markStopping();

        publisher.publishSnapshot(elevator);

        assertSnapshot(messages, elevator.getId(), "7", "Stopping at 7", "0",
                String.valueOf(elevator.getState().ordinal()), "Stopping");
    }

    @Test
    void publishSnapshot_publishesIdleStateAndDirection() {
        Elevator elevator = createElevator(ELEVATOR_ID);

        publisher.publishSnapshot(elevator);

        assertSnapshot(messages, elevator.getId(), "1", "Idle", "0",
                String.valueOf(elevator.getState().ordinal()), "Idle");
    }

    @Test
    void publishQueued_postsQueuedCommandMessage() {
        Elevator elevator = createElevator(2);

        publisher.publishQueued(elevator, 3, 8);

        assertEquals("Queued 3:8", messages.getMessage(QueueType.OUTPUT, elevator.getId(), 'C', true));
    }

    @Test
    void publishInfo_postsInfoMessage() {
        Elevator elevator = createElevator(2);

        publisher.publishInfo(elevator, "custom info");

        assertEquals("custom info", messages.getMessage(QueueType.OUTPUT, elevator.getId(), 'I', true));
    }

    private Elevator createElevator(int elevatorId) {
        return new Elevator(elevatorId, MIN_FLOOR, MAX_FLOOR);
    }

    private void assertSnapshot(Messages messages, int elevatorId, String floor, String command,
            String people, String state, String info) {
        assertEquals(floor, messages.getMessage(QueueType.OUTPUT, elevatorId, 'F', true));
        assertEquals(command, messages.getMessage(QueueType.OUTPUT, elevatorId, 'C', true));
        assertEquals(people, messages.getMessage(QueueType.OUTPUT, elevatorId, 'P', true));
        assertEquals(state, messages.getMessage(QueueType.OUTPUT, elevatorId, 'S', true));
        assertEquals(info, messages.getMessage(QueueType.OUTPUT, elevatorId, 'I', true));
    }
}
