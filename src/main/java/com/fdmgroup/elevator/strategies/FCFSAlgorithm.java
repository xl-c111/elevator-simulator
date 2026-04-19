package com.fdmgroup.elevator.strategies;

import java.util.List;
import com.fdmgroup.elevator.models.Elevator;

/**
 * First-come, first-served strategy for elevator assignment.
 */
public class FCFSAlgorithm implements SchedulingStrategy {

    /**
     * Selects an elevator using FCFS rules.
     *
     * @param elevators available elevators
     * @param src source floor
     * @param dest destination floor
     * @param capacity passenger count, or {@code null}
     * @return selected elevator
     */
    @Override
    public Elevator selectElevator(List<Elevator> elevators, int src, int dest, Integer capacity) {
        for (Elevator e : elevators) {
            if (!e.isMoving()) {
                return e; // pick the first idle elevator
            }
        }
        return elevators.get(0); // fallback to the first elevator
    }

}
