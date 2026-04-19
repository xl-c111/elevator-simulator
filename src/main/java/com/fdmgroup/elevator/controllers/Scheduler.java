package com.fdmgroup.elevator.controllers;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.strategies.FCFSAlgorithm;
import com.fdmgroup.elevator.strategies.LOOKAlgorithm;
import com.fdmgroup.elevator.strategies.SSTFAlgorithm;
import com.fdmgroup.elevator.strategies.SchedulingStrategy;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Assigns validated requests to elevators using the configured strategy.
 */
public class Scheduler implements Runnable {
    private static final Logger LOGGER = LogManager.getLogger(Scheduler.class);

    private Messages messages;
    private List<Elevator> elevators;
    private SchedulingStrategy strategy;

    /**
     * Creates a scheduler.
     *
     * @param messages shared message bus
     * @param elevators elevators managed by the scheduler
     */
    public Scheduler(Messages messages, List<Elevator> elevators) {
        this.messages = messages;
        this.elevators = elevators;
    }

    /**
     * Gets the current scheduling strategy.
     *
     * @return scheduling strategy
     */
    public SchedulingStrategy getSchedulingStrategy() {
        return strategy;
    }

    /**
     * Sets the current scheduling strategy.
     *
     * @param strategy scheduling strategy to use
     */
    public void setSchedulingStrategy(SchedulingStrategy strategy) {
        this.strategy = strategy;
    }

    /**
     * Sets the scheduling strategy by name.
     *
     * @param strategy strategy name
     */
    public void setSchedulingStrategyByName(String strategy) {
        if (strategy.equals("FCFS")) {
            setSchedulingStrategy(new FCFSAlgorithm());
        } else if (strategy.equals("SSTF")) {
            setSchedulingStrategy(new SSTFAlgorithm());
        } else if (strategy.equals("LOOK")) {
            setSchedulingStrategy(new LOOKAlgorithm());
        }
    }

    /**
     * Runs the scheduler loop.
     */
    @Override
    public void run() {
        while (true) {
            String msg = messages.getMessage(QueueType.INPUT, 0, 'F', false);

            if (msg != null) {
                String[] parts = msg.split(":");
                int source = Integer.parseInt(parts[0]);
                int destination = Integer.parseInt(parts[1]);
                int passengerCount = parts.length == 3 ? Integer.parseInt(parts[2]) : 0;
                Elevator elevator = strategy.selectElevator(getAssignableElevators(), source, destination,
                        passengerCount);

                if (elevator != null) {
                    messages.getMessage(QueueType.INPUT, 0, 'F', true);
                    elevator.reserveAssignment();
                    messages.postMessage(QueueType.INPUT, elevator.getId(), 'M', source + ":" + passengerCount);
                    elevator.setNextTarget(destination);

                    LOGGER.info("Assigned elevator {} to pickup {} and destination {}", elevator.getId(), source,
                            destination);
                }
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private List<Elevator> getAssignableElevators() {
        List<Elevator> idleElevators = new ArrayList<>();
        for (Elevator elevator : elevators) {
            if (elevator.isIdleForAssignment()) {
                idleElevators.add(elevator);
            }
        }
        return idleElevators.isEmpty() ? elevators : idleElevators;
    }
}
