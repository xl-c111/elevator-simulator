package com.fdmgroup.elevator.strategies;

import java.util.List;
import java.util.function.Predicate;

import com.fdmgroup.elevator.models.Elevator;

/**
 * LOOK-based strategy that prefers elevators already moving toward the request.
 */
public class LOOKAlgorithm implements SchedulingStrategy {

    /**
     * Selects an elevator using LOOK-style dispatch rules.
     *
     * @param elevators available elevators
     * @param src source floor
     * @param dest destination floor
     * @param capacity passenger count, or {@code null}
     * @return selected elevator
     */
    @Override
    public Elevator selectElevator(List<Elevator> elevators, int src, int dest, Integer capacity) {
        boolean requestGoingUp = dest > src;

        // First, prefer elevators already moving in the request's direction and toward
        // it
        Elevator best = findClosest(elevators, src, e -> e.isMoving() && e.isGoingUp() == requestGoingUp
                && isMovingTowards(e, src));

        // Second, prefer idle elevators
        if (best == null) {
            best = findClosest(elevators, src, e -> !e.isMoving());
        }

        // Final fallback: any elevator
        if (best == null) {
            best = findClosest(elevators, src, e -> true);
        }

        return best;
    }

    private Elevator findClosest(List<Elevator> elevators, int sourceFloor, Predicate<Elevator> filter) {
        Elevator best = null;
        int bestDistance = Integer.MAX_VALUE;

        for (Elevator e : elevators) {
            if (filter.test(e)) {
                int distance = Math.abs(e.getCurrentFloor() - sourceFloor);
                if (distance < bestDistance) {
                    best = e;
                    bestDistance = distance;
                }
            }
        }

        return best;
    }

    private boolean isMovingTowards(Elevator elevator, int sourceFloor) {
        return elevator.isGoingUp() ? sourceFloor >= elevator.getCurrentFloor()
                : sourceFloor <= elevator.getCurrentFloor();
    }

}
