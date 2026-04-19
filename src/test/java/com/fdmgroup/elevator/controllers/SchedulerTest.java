package com.fdmgroup.elevator.controllers;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.strategies.LOOKAlgorithm;
import com.fdmgroup.elevator.messaging.Messages;

class SchedulerTest {

    @Test
    void run_prefersStillIdleElevatorWhenFirstElevatorAlreadyReserved() throws Exception {
        Messages messages = new Messages();
        Elevator elevator1 = new Elevator(1, 1, 10);
        Elevator elevator2 = new Elevator(2, 1, 10);
        elevator1.setCurrentFloor(1);
        elevator2.setCurrentFloor(10);

        Scheduler scheduler = new Scheduler(messages, List.of(elevator1, elevator2));
        scheduler.setSchedulingStrategy(new LOOKAlgorithm());

        Thread schedulerThread = startThread(scheduler, "scheduler-test");
        Thread controller1 = startThread(new ElevatorController(elevator1, messages), "scheduler-test-e1");
        Thread controller2 = startThread(new ElevatorController(elevator2, messages), "scheduler-test-e2");

        messages.postMessage(QueueType.INPUT, 0, 'F', "2:3");
        messages.postMessage(QueueType.INPUT, 0, 'F', "4:5");

        waitUntil(() -> elevator2.getPendingAssignmentCount() > 0 || elevator2.hasPendingWork(), 3000);

        assertTrue(elevator2.getPendingAssignmentCount() > 0 || elevator2.hasPendingWork());

        stopThread(controller1);
        stopThread(controller2);
        stopThread(schedulerThread);
    }

    private Thread startThread(Runnable runnable, String name) {
        Thread thread = new Thread(runnable, name);
        thread.start();
        return thread;
    }

    private void stopThread(Thread thread) throws Exception {
        if (!thread.isAlive()) {
            return;
        }
        thread.interrupt();
        thread.join(1500);
    }

    private void waitUntil(Check check, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() <= deadline) {
            if (check.evaluate()) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out waiting for scheduler state change");
    }

    @FunctionalInterface
    private interface Check {
        boolean evaluate();
    }
}
