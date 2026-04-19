package com.fdmgroup.elevator.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.enums.State;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Unit tests for ElevatorController, covering snapshot publication, scheduler
 * message handling, shutdown behavior, and controller error reporting.
 */
class ElevatorControllerTest {

    private static final int ELEVATOR_ID = 1;
    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 10;

    private Elevator elevator;
    private Messages messages;
    private Thread controllerThread;

    @BeforeEach
    void setUp() {
        elevator = createElevator();
        messages = new Messages();
        controllerThread = null;
    }

    @AfterEach
    void tearDown() throws Exception {
        stopThread(controllerThread);
    }

    @Test
    void run_publishesInitialSnapshot() throws Exception {
        startController(elevator);

        String floor = waitForOutput(ELEVATOR_ID, 'F', 1000);
        String command = waitForOutput(ELEVATOR_ID, 'C', 1000);
        String people = waitForOutput(ELEVATOR_ID, 'P', 1000);
        String state = waitForOutput(ELEVATOR_ID, 'S', 1000);

        assertEquals("1", floor);
        assertEquals("Idle", command);
        assertEquals("0", people);
        assertEquals(String.valueOf(State.IDLE.ordinal()), state);
    }

    @Test
    void run_processesValidPickupAndQueuesRequest() throws Exception {
        elevator.setNextTarget(4);
        messages.postMessage(QueueType.INPUT, ELEVATOR_ID, 'M', "1");

        startController(elevator);

        String queued = waitForOutputContains(ELEVATOR_ID, 'C', "Queued 1:4", 1500);
        assertEquals("Queued 1:4", queued);
        assertTrue(elevator.hasPendingWork() || elevator.getCurrentFloor() > 1);
    }

    @Test
    void run_rejectsInvalidPickupPayload() throws Exception {
        messages.postMessage(QueueType.INPUT, ELEVATOR_ID, 'M', "abc");

        startController(elevator);

        String info = waitForOutputContains(ELEVATOR_ID, 'I', "Invalid pickup floor", 1500);
        assertTrue(info.contains("Invalid pickup floor"));
    }

    @Test
    void run_rejectsInvalidPassengerCountPayload() throws Exception {
        messages.postMessage(QueueType.INPUT, ELEVATOR_ID, 'M', "2:abc");

        startController(elevator);

        String info = waitForOutputContains(ELEVATOR_ID, 'I', "Invalid passenger count", 1500);
        assertTrue(info.contains("Invalid passenger count"));
    }

    @Test
    void run_reportsInvalidRequestWhenModelRejectsParsedValues() throws Exception {
        elevator.setNextTarget(4);
        messages.postMessage(QueueType.INPUT, ELEVATOR_ID, 'M', "0:2");

        startController(elevator);

        String info = waitForOutputContains(ELEVATOR_ID, 'I', "Invalid request 0:4", 2000);
        assertEquals("Invalid request 0:4", info);
    }

    @Test
    void run_reportsMissingDestinationWhenNotAssigned() throws Exception {
        messages.postMessage(QueueType.INPUT, ELEVATOR_ID, 'M', "2");

        startController(elevator);

        String info = waitForOutputContains(ELEVATOR_ID, 'I', "Missing destination for pickup: 2", 3500);
        assertEquals("Missing destination for pickup: 2", info);
    }

    @Test
    void run_stopsOnShutdownEvent() throws Exception {
        startController(elevator);

        messages.postMessage(QueueType.INPUT, ELEVATOR_ID, 'E', "stop");
        controllerThread.join(1500);

        assertFalse(controllerThread.isAlive());
        assertEquals(State.IDLE, elevator.getState());
    }

    @Test
    void run_publishesControllerErrorWhenModelThrowsRuntimeException() throws Exception {
        elevator = new Elevator(ELEVATOR_ID, MIN_FLOOR, MAX_FLOOR) {
            @Override
            public synchronized boolean hasPendingWork() {
                throw new IllegalStateException("boom");
            }
        };
        startController(elevator);

        String info = waitForOutputContains(ELEVATOR_ID, 'I', "Controller error: boom", 1500);
        assertEquals("Controller error: boom", info);
    }

    private void startController(Elevator elevator) {
        controllerThread = new Thread(new ElevatorController(elevator, messages), "test-elevator-controller");
        controllerThread.start();
    }

    private void stopThread(Thread thread) throws Exception {
        if (thread == null) {
            return;
        }
        if (!thread.isAlive()) {
            return;
        }
        thread.interrupt();
        thread.join(1500);
    }

    private String waitForOutput(int elevatorId, char type, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() <= deadline) {
            String value = messages.getMessage(QueueType.OUTPUT, elevatorId, type, true);
            if (value != null) {
                return value;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out waiting for OUTPUT " + type + " for elevator " + elevatorId);
    }

    private String waitForOutputContains(int elevatorId, char type, String fragment, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() <= deadline) {
            String value = messages.getMessage(QueueType.OUTPUT, elevatorId, type, true);
            if (value != null && value.contains(fragment)) {
                return value;
            }
            Thread.sleep(20);
        }
        throw new AssertionError(
                "Timed out waiting for OUTPUT " + type + " containing \"" + fragment + "\" for elevator " + elevatorId);
    }

    private Elevator createElevator() {
        return new Elevator(ELEVATOR_ID, MIN_FLOOR, MAX_FLOOR);
    }
}
