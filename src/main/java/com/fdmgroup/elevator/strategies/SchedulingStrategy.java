package com.fdmgroup.elevator.strategies;

import java.util.List;

import com.fdmgroup.elevator.models.Elevator;

/**
 * Strategy interface for selecting an elevator for a request.
 */
public interface SchedulingStrategy {
    /**
     * Selects an elevator for a request.
     *
     * @param elevators available elevators
     * @param src source floor
     * @param dest destination floor
     * @param capacity passenger count, or {@code null}
     * @return selected elevator
     */
    Elevator selectElevator(List<Elevator> elevators, int src, int dest, Integer capacity);
}
