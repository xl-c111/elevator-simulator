package com.fdmgroup.elevator.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for the Route model, including default state, stop/target queue
 * updates, defensive-copy getters, stop consumption, and restored route state.
 */
class RouteTest {

    @Test
    void newRoute_startsEmpty() {
        Route route = new Route();

        assertFalse(route.hasPendingWork());
        assertEquals(0, route.getPendingStopCount());
        assertTrue(route.getPendingStops().isEmpty());
        assertTrue(route.getAssignedDestinations().isEmpty());
        assertTrue(route.getPendingPickups().isEmpty());
        assertTrue(route.getPickupDestinations().isEmpty());
        assertTrue(route.getPickupCapacities().isEmpty());
        assertTrue(route.getDropoffCounts().isEmpty());
        assertNull(route.pollNextTarget());
        assertNull(route.higherStopThan(5));
        assertNull(route.lowerStopThan(5));
        assertFalse(route.shouldStopAt(5));
    }

    @Test
    void addExternalRequest_tracksPickupDestinationAndCapacity() {
        Route route = new Route();

        route.addExternalRequest(3, 7, 2);

        assertTrue(route.hasPendingWork());
        assertEquals(1, route.getPendingStopCount());
        assertEquals(new TreeSet<>(Set.of(3)), route.getPendingStops());
        assertEquals(Set.of(3), route.getPendingPickups());
        assertEquals(7, route.getPickupDestinations().get(3).peekFirst());
        assertEquals(2, route.getPickupCapacities().get(3).peekFirst());
        assertTrue(route.shouldStopAt(3));
        assertNull(route.higherStopThan(3));
        assertNull(route.lowerStopThan(3));
    }

    @Test
    void addInternalDestination_andTargetQueue_areTrackedSeparately() {
        Route route = new Route();

        route.addInternalDestination(4);
        route.addInternalDestination(8);
        route.setNextTarget(6);
        route.setNextTarget(9);

        assertEquals(2, route.getPendingStopCount());
        assertEquals(6, route.pollNextTarget());
        assertEquals(9, route.pollNextTarget());
        assertNull(route.pollNextTarget());
        assertEquals(8, route.higherStopThan(4));
        assertEquals(4, route.lowerStopThan(8));
    }

    @Test
    void getters_returnDefensiveCopies() {
        Route route = new Route();
        route.addExternalRequest(2, 6, 3);
        route.setNextTarget(8);

        var pendingStops = route.getPendingStops();
        var assignedDestinations = route.getAssignedDestinations();
        var pendingPickups = route.getPendingPickups();
        var pickupDestinations = route.getPickupDestinations();
        var pickupCapacities = route.getPickupCapacities();
        var dropoffCounts = route.getDropoffCounts();

        pendingStops.add(99);
        assignedDestinations.clear();
        pendingPickups.clear();
        pickupDestinations.get(2).clear();
        pickupCapacities.get(2).clear();
        dropoffCounts.put(6, 100);

        assertEquals(new TreeSet<>(Set.of(2)), route.getPendingStops());
        assertEquals(8, route.getAssignedDestinations().peekFirst());
        assertEquals(Set.of(2), route.getPendingPickups());
        assertEquals(6, route.getPickupDestinations().get(2).peekFirst());
        assertEquals(3, route.getPickupCapacities().get(2).peekFirst());
        assertTrue(route.getDropoffCounts().isEmpty());
    }

    @Test
    void consumeStopAt_removesSimpleStopWithoutChangingPassengers() {
        Route route = new Route();
        route.addInternalDestination(5);

        int people = route.consumeStopAt(5, 4);

        assertEquals(4, people);
        assertFalse(route.hasPendingWork());
        assertFalse(route.shouldStopAt(5));
    }

    @Test
    void consumeStopAt_releasesDropoffPassengers() {
        Route route = new Route();
        route.restoreState(new TreeSet<>(Set.of(7)), new ArrayDeque<>(), Set.of(), Map.of(), Map.of(), Map.of(7, 3));

        int people = route.consumeStopAt(7, 5);

        assertEquals(2, people);
        assertTrue(route.getDropoffCounts().isEmpty());
        assertFalse(route.hasPendingWork());
    }

    @Test
    void consumeStopAt_releasesBoardedDestinationsAndPassengerCounts() {
        Route route = new Route();
        Map<Integer, Deque<Integer>> destinations = new HashMap<>();
        destinations.put(4, new ArrayDeque<>(List.of(8, 9)));
        Map<Integer, Deque<Integer>> capacities = new HashMap<>();
        capacities.put(4, new ArrayDeque<>(List.of(2, 1)));
        route.restoreState(new TreeSet<>(Set.of(4)), new ArrayDeque<>(), Set.of(4), destinations, capacities, Map.of());

        int people = route.consumeStopAt(4, 1);

        assertEquals(4, people);
        assertEquals(new TreeSet<>(Set.of(8, 9)), route.getPendingStops());
        assertEquals(Map.of(8, 2, 9, 1), route.getDropoffCounts());
        assertTrue(route.getPendingPickups().isEmpty());
        assertTrue(route.getPickupDestinations().isEmpty());
        assertTrue(route.getPickupCapacities().isEmpty());
    }

    @Test
    void consumeStopAt_handlesPendingPickupWithoutDestinationBucket() {
        Route route = new Route();
        route.restoreState(new TreeSet<>(Set.of(5)), new ArrayDeque<>(), Set.of(5), Map.of(), Map.of(), Map.of());

        int people = route.consumeStopAt(5, 2);

        assertEquals(2, people);
        assertFalse(route.hasPendingWork());
        assertTrue(route.getPendingPickups().isEmpty());
    }

    @Test
    void consumeStopAt_defaultsPassengerCountToZeroWhenCapacityQueueMissing() {
        Route route = new Route();
        Map<Integer, Deque<Integer>> destinations = new HashMap<>();
        destinations.put(3, new ArrayDeque<>(List.of(6)));
        route.restoreState(new TreeSet<>(Set.of(3)), new ArrayDeque<>(), Set.of(3), destinations, null, Map.of());

        int people = route.consumeStopAt(3, 4);

        assertEquals(4, people);
        assertEquals(new TreeSet<>(Set.of(6)), route.getPendingStops());
        assertEquals(Map.of(6, 0), route.getDropoffCounts());
    }

    @Test
    void restoreState_copiesAllProvidedCollections_andIgnoresNulls() {
        Route route = new Route();
        TreeSet<Integer> pendingStops = new TreeSet<>(Set.of(2, 10));
        ArrayDeque<Integer> assignedDestinations = new ArrayDeque<>(List.of(11));
        Set<Integer> pendingPickups = Set.of(2);
        Map<Integer, Deque<Integer>> pickupDestinations = new HashMap<>();
        pickupDestinations.put(2, new ArrayDeque<>(List.of(10)));
        Map<Integer, Deque<Integer>> pickupCapacities = new HashMap<>();
        pickupCapacities.put(2, new ArrayDeque<>(List.of(5)));
        Map<Integer, Integer> dropoffCounts = Map.of(8, 2);

        route.restoreState(pendingStops, assignedDestinations, pendingPickups, pickupDestinations, pickupCapacities,
                dropoffCounts);

        pendingStops.clear();
        assignedDestinations.clear();
        pickupDestinations.get(2).clear();
        pickupCapacities.get(2).clear();

        assertEquals(new TreeSet<>(Set.of(2, 10)), route.getPendingStops());
        assertEquals(11, route.getAssignedDestinations().peekFirst());
        assertEquals(Set.of(2), route.getPendingPickups());
        assertEquals(10, route.getPickupDestinations().get(2).peekFirst());
        assertEquals(5, route.getPickupCapacities().get(2).peekFirst());
        assertEquals(Map.of(8, 2), route.getDropoffCounts());

        Route emptyRestoreRoute = new Route();
        emptyRestoreRoute.restoreState(null, null, null, null, null, null);
        assertFalse(emptyRestoreRoute.hasPendingWork());
        assertTrue(emptyRestoreRoute.getAssignedDestinations().isEmpty());
    }
}
