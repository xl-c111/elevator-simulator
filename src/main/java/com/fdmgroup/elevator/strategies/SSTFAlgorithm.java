package com.fdmgroup.elevator.strategies;

import java.util.List;

import com.fdmgroup.elevator.models.Elevator;

/**
 * Shortest-seek-time-first strategy for elevator assignment.
 */
public class SSTFAlgorithm implements SchedulingStrategy {

    /**
     * Selects the closest elevator to the source floor.
     *
     * @param elevators available elevators
     * @param src source floor
     * @param dest destination floor
     * @param capacity passenger count, or {@code null}
     * @return selected elevator
     */
    @Override
    public Elevator selectElevator(List<Elevator> elevators, int src, int dest, Integer capacity) {
        return elevators.stream()
                .min((e1, e2) -> Integer.compare(getDistance(e1, src), getDistance(e2, src)))
                .orElse(null);
    }

    private int getDistance(Elevator elevator, int sourceFloor) {
        return Math.abs(elevator.getCurrentFloor() - sourceFloor);
    }

}
