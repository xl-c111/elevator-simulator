package com.fdmgroup.elevator.models;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Stores the elevator's pending stops, assigned targets, and passenger transfer
 * bookkeeping.
 */
final class Route {

    private final NavigableSet<Integer> pendingStops = new TreeSet<>();
    private final Deque<Integer> assignedDestinations = new ArrayDeque<>();
    private final Set<Integer> pendingPickups = new HashSet<>();
    private final Map<Integer, Deque<Integer>> pickupDestinations = new HashMap<>();
    private final Map<Integer, Deque<Integer>> pickupCapacities = new HashMap<>();
    private final Map<Integer, Integer> dropoffCounts = new HashMap<>();

    /**
     * Adds an external pickup request and defers its destination until boarding.
     *
     * @param sourceFloor      pickup floor
     * @param destinationFloor destination floor to release after pickup
     * @param passengerCount   number of passengers for the request
     */
    void addExternalRequest(int sourceFloor, int destinationFloor, int passengerCount) {
        enqueueStop(sourceFloor);
        pendingPickups.add(sourceFloor);
        pickupDestinations.computeIfAbsent(sourceFloor, key -> new ArrayDeque<>()).addLast(destinationFloor);
        pickupCapacities.computeIfAbsent(sourceFloor, key -> new ArrayDeque<>()).addLast(passengerCount);
    }

    /**
     * Adds an internal destination directly to the pending stop set.
     *
     * @param destinationFloor destination floor
     */
    void addInternalDestination(int destinationFloor) {
        enqueueStop(destinationFloor);
    }

    /**
     * Checks whether any stop is still queued.
     *
     * @return true when pending work exists
     */
    boolean hasPendingWork() {
        return !pendingStops.isEmpty();
    }

    /**
     * Gets the number of pending stop floors.
     *
     * @return pending stop count
     */
    int getPendingStopCount() {
        return pendingStops.size();
    }

    /**
     * Gets a copy of the pending stop floors.
     *
     * @return sorted pending stops
     */
    NavigableSet<Integer> getPendingStops() {
        return new TreeSet<>(pendingStops);
    }

    /**
     * Gets a copy of the assigned destination queue.
     *
     * @return assigned destination queue
     */
    Deque<Integer> getAssignedDestinations() {
        return new ArrayDeque<>(assignedDestinations);
    }

    /**
     * Gets the pickup floors that still require boarding.
     *
     * @return pending pickup floors
     */
    Set<Integer> getPendingPickups() {
        return new HashSet<>(pendingPickups);
    }

    /**
     * Gets a copy of pickup-to-destination mappings.
     *
     * @return pickup destination queues keyed by pickup floor
     */
    Map<Integer, Deque<Integer>> getPickupDestinations() {
        Map<Integer, Deque<Integer>> copy = new HashMap<>();
        pickupDestinations.forEach((floor, destinations) -> copy.put(floor, new ArrayDeque<>(destinations)));
        return copy;
    }

    /**
     * Gets a copy of pickup passenger counts.
     *
     * @return passenger count queues keyed by pickup floor
     */
    Map<Integer, Deque<Integer>> getPickupCapacities() {
        Map<Integer, Deque<Integer>> copy = new HashMap<>();
        pickupCapacities.forEach((floor, capacities) -> copy.put(floor, new ArrayDeque<>(capacities)));
        return copy;
    }

    /**
     * Gets the remaining passenger counts for each drop-off floor.
     *
     * @return drop-off counts keyed by destination floor
     */
    Map<Integer, Integer> getDropoffCounts() {
        return new HashMap<>(dropoffCounts);
    }

    /**
     * Queues the next scheduler-assigned destination.
     *
     * @param destinationFloor destination floor
     */
    void setNextTarget(int destinationFloor) {
        assignedDestinations.addLast(destinationFloor);
    }

    /**
     * Polls the next scheduler-assigned destination.
     *
     * @return next destination or null if none exists
     */
    Integer pollNextTarget() {
        return assignedDestinations.pollFirst();
    }

    /**
     * Checks whether the specified floor is a pending stop.
     *
     * @param floor floor to check
     * @return true when the elevator should stop at that floor
     */
    boolean shouldStopAt(int floor) {
        return pendingStops.contains(floor);
    }

    /**
     * Finds the nearest pending stop above the given floor.
     *
     * @param floor current floor
     * @return next higher stop, or null if none exists
     */
    Integer higherStopThan(int floor) {
        return pendingStops.higher(floor);
    }

    /**
     * Finds the nearest pending stop below the given floor.
     *
     * @param floor current floor
     * @return next lower stop, or null if none exists
     */
    Integer lowerStopThan(int floor) {
        return pendingStops.lower(floor);
    }

    /**
     * Services the current floor by removing the stop, releasing passengers, and
     * activating any boarded destinations.
     *
     * @param floor         floor being serviced
     * @param currentPeople passenger count before servicing
     * @return passenger count after servicing
     */
    int consumeStopAt(int floor, int currentPeople) {
        pendingStops.remove(floor);
        int updatedPeople = releasePassengersAtDestination(floor, currentPeople);
        return releaseDestinationsForPickup(floor, updatedPeople);
    }

    /**
     * Restores queued route state from serialized data.
     *
     * @param pendingStops         pending stop floors
     * @param assignedDestinations assigned destination queue
     * @param pendingPickups       pickup floors awaiting boarding
     * @param pickupDestinations   pickup-to-destination mappings
     * @param pickupCapacities     pickup passenger count mappings
     * @param dropoffCounts        passengers waiting to leave at each destination
     */
    void restoreState(NavigableSet<Integer> pendingStops, Deque<Integer> assignedDestinations,
            Set<Integer> pendingPickups,
            Map<Integer, Deque<Integer>> pickupDestinations, Map<Integer, Deque<Integer>> pickupCapacities,
            Map<Integer, Integer> dropoffCounts) {
        copyInto(this.pendingStops, pendingStops);
        copyInto(this.assignedDestinations, assignedDestinations);
        copyInto(this.pendingPickups, pendingPickups);
        copyDequeMap(this.pickupDestinations, pickupDestinations);
        copyDequeMap(this.pickupCapacities, pickupCapacities);
        if (dropoffCounts != null) {
            this.dropoffCounts.putAll(dropoffCounts);
        }
    }

    private void enqueueStop(int floor) {
        pendingStops.add(floor);
    }

    private int releaseDestinationsForPickup(int floor, int currentPeople) {
        if (!pendingPickups.remove(floor)) {
            return currentPeople;
        }
        Deque<Integer> destinations = pickupDestinations.remove(floor);
        Deque<Integer> capacities = pickupCapacities.remove(floor);
        if (destinations == null) {
            return currentPeople;
        }

        int updatedPeople = currentPeople;
        while (!destinations.isEmpty()) {
            int destination = destinations.removeFirst();
            int passengerCount = capacities != null && !capacities.isEmpty() ? capacities.removeFirst() : 0;
            updatedPeople += passengerCount;
            dropoffCounts.merge(destination, passengerCount, Integer::sum);
            enqueueStop(destination);
        }
        return updatedPeople;
    }

    private int releasePassengersAtDestination(int floor, int currentPeople) {
        Integer leavingPassengers = dropoffCounts.remove(floor);
        if (leavingPassengers == null) {
            return currentPeople;
        }
        return currentPeople - leavingPassengers;
    }

    private <T> void copyInto(java.util.Collection<T> target, java.util.Collection<T> source) {
        if (source != null) {
            target.addAll(source);
        }
    }

    private void copyDequeMap(Map<Integer, Deque<Integer>> target, Map<Integer, Deque<Integer>> source) {
        if (source == null) {
            return;
        }
        source.forEach((floor, values) -> target.put(floor, new ArrayDeque<>(values)));
    }
}
