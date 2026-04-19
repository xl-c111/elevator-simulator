package com.fdmgroup.elevator.models;

import java.util.Deque;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fdmgroup.elevator.enums.State;

/**
 * Elevator domain model that stores position, direction, state, and queued
 * stops.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Elevator {

	private final int id;
	private final int minFloor;
	private final int maxFloor;

	private int currentFloor;
	private boolean isGoingUp;
	private State state;
	private int people;
	private int pendingAssignments;

	private final Route route;

	/**
	 * Creates an elevator model.
	 *
	 * @param id       elevator identifier
	 * @param minFloor minimum floor supported by the elevator
	 * @param maxFloor maximum floor supported by the elevator
	 */
	public Elevator(int id, int minFloor, int maxFloor) {
		this.id = id;
		this.minFloor = minFloor;
		this.maxFloor = maxFloor;
		this.currentFloor = minFloor;
		this.isGoingUp = true;
		this.state = State.IDLE;
		this.people = 0;
		this.pendingAssignments = 0;
		this.route = new Route();
	}

	/**
	 * Creates an elevator from persisted state.
	 *
	 * @param id elevator identifier
	 * @param minFloor minimum floor supported by the elevator
	 * @param maxFloor maximum floor supported by the elevator
	 * @param currentFloor current floor
	 * @param state current state
	 * @param people current passenger count
	 * @param isGoingUp current direction
	 * @param pendingStops pending stop floors
	 * @param assignedDestinations assigned destination queue
	 * @param pendingPickups pending pickup floors
	 * @param pickupDestinations pickup destination mappings
	 * @param pickupCapacities pickup passenger count mappings
	 * @param dropoffCounts passenger drop-off counts
	 */
	@JsonCreator
	public Elevator(@JsonProperty("id") int id, @JsonProperty("minFloor") int minFloor,
			@JsonProperty("maxFloor") int maxFloor, @JsonProperty("currentFloor") int currentFloor,
			@JsonProperty("state") State state, @JsonProperty("people") int people,
			@JsonProperty("goingUp") boolean isGoingUp,
			@JsonProperty("pendingStops") NavigableSet<Integer> pendingStops,
			@JsonProperty("assignedDestinations") Deque<Integer> assignedDestinations,
			@JsonProperty("pendingPickups") Set<Integer> pendingPickups,
			@JsonProperty("pickupDestinations") Map<Integer, Deque<Integer>> pickupDestinations,
			@JsonProperty("pickupCapacities") Map<Integer, Deque<Integer>> pickupCapacities,
			@JsonProperty("dropoffCounts") Map<Integer, Integer> dropoffCounts) {
		this(id, minFloor, maxFloor);
		restoreState(currentFloor, state, people, isGoingUp, pendingStops, assignedDestinations, pendingPickups,
				pickupDestinations, pickupCapacities, dropoffCounts);
	}

	/**
	 * Gets the elevator id.
	 *
	 * @return elevator id
	 */
	public int getId() {
		return id;
	}

	/**
	 * Gets the configured minimum floor.
	 *
	 * @return minimum floor
	 */
	public int getMinFloor() {
		return minFloor;
	}

	/**
	 * Gets the configured maximum floor.
	 *
	 * @return maximum floor
	 */
	public int getMaxFloor() {
		return maxFloor;
	}

	/**
	 * Gets the current floor.
	 *
	 * @return current floor
	 */
	public synchronized int getCurrentFloor() {
		return currentFloor;
	}

	/**
	 * Checks whether the elevator is currently moving.
	 *
	 * @return true if moving; false otherwise
	 */
	public synchronized boolean isMoving() {
		return state == State.MOVING;
	}

	/**
	 * Checks whether the elevator is idle and available for assignment.
	 *
	 * @return true when the elevator can accept a new assignment
	 */
	public synchronized boolean isIdleForAssignment() {
		return state == State.IDLE && !route.hasPendingWork() && pendingAssignments == 0;
	}

	/**
	 * Reserves one pending assignment slot.
	 */
	public synchronized void reserveAssignment() {
		pendingAssignments++;
	}

	/**
	 * Consumes one reserved assignment slot.
	 */
	public synchronized void consumeReservedAssignment() {
		if (pendingAssignments > 0) {
			pendingAssignments--;
		}
	}

	/**
	 * Gets the number of reserved assignments.
	 *
	 * @return reserved assignment count
	 */
	public synchronized int getPendingAssignmentCount() {
		return pendingAssignments;
	}

	/**
	 * Checks whether the current direction is upward.
	 *
	 * @return true if direction is up; false if down
	 */
	public synchronized boolean isGoingUp() {
		return isGoingUp;
	}

	/**
	 * Gets the current elevator state.
	 *
	 * @return current state
	 */
	public synchronized State getState() {
		return state;
	}

	/**
	 * Gets the current passenger count.
	 *
	 * @return passenger count
	 */
	public synchronized int getPeople() {
		return people;
	}

	/**
	 * Adds an external request consisting of pickup and destination floors.
	 *
	 * @param sourceFloor      pickup floor
	 * @param destinationFloor destination floor
	 * @return true when accepted; false when source and destination are the same
	 * @throws IllegalArgumentException if either floor is out of range
	 */
	public synchronized boolean addExternalRequest(int sourceFloor, int destinationFloor) {
		return addExternalRequest(sourceFloor, destinationFloor, 0);
	}

	/**
	 * Adds an external request consisting of pickup, destination, and passenger
	 * count.
	 *
	 * @param sourceFloor      pickup floor
	 * @param destinationFloor destination floor
	 * @param passengerCount   number of passengers for this request
	 * @return true when accepted; false when source and destination are the same
	 * @throws IllegalArgumentException if any value is invalid
	 */
	public synchronized boolean addExternalRequest(int sourceFloor, int destinationFloor, int passengerCount) {
		validateFloor(sourceFloor);
		validateFloor(destinationFloor);
		validatePassengerCount(passengerCount);
		if (sourceFloor == destinationFloor) {
			return false;
		}
		route.addExternalRequest(sourceFloor, destinationFloor, passengerCount);
		activateAfterQueueUpdate();
		return true;
	}

	/**
	 * Adds an internal destination selected inside the elevator.
	 *
	 * @param destinationFloor destination floor
	 * @return true when accepted
	 * @throws IllegalArgumentException if destination is out of range
	 */
	public synchronized boolean addInternalDestination(int destinationFloor) {
		validateFloor(destinationFloor);
		route.addInternalDestination(destinationFloor);
		activateAfterQueueUpdate();
		return true;
	}

	/**
	 * Advances the elevator by one floor step in the current simulation cycle. If
	 * no work exists, elevator becomes idle. If the current floor is a stop, the
	 * state changes to stopping.
	 */
	public synchronized void stepOneFloor() {
		if (!route.hasPendingWork()) {
			markIdle();
			return;
		}

		if (shouldStopAtCurrentFloor()) {
			markStopping();
			return;
		}

		updateDirectionIfNeeded();

		if (isGoingUp && currentFloor < maxFloor) {
			currentFloor++;

		} else if (!isGoingUp && currentFloor > minFloor) {
			currentFloor--;
		}

		markMoving();
	}

	/**
	 * Removes the current floor from pending stops after servicing it.
	 */
	public synchronized void consumeStopAtCurrentFloor() {
		people = route.consumeStopAt(currentFloor, people);
		if (!route.hasPendingWork()) {
			markIdle();
			return;
		}
		updateDirectionIfNeeded();
	}

	/**
	 * Marks elevator state as stopping.
	 */
	public synchronized void markStopping() {
		setState(State.STOPPING);
	}

	/**
	 * Marks elevator state as moving.
	 */
	public synchronized void markMoving() {
		setState(State.MOVING);
	}

	/**
	 * Marks elevator state as idle.
	 */
	public synchronized void markIdle() {
		setState(State.IDLE);
	}

	/**
	 * Checks whether there are pending stops.
	 *
	 * @return true if pending stops exist; false otherwise
	 */
	public synchronized boolean hasPendingWork() {
		return route.hasPendingWork();
	}

	/**
	 * Queues a destination paired with a scheduler pickup message.
	 *
	 * @param destinationFloor destination floor
	 * @throws IllegalArgumentException if destination is out of range
	 */
	public synchronized void setNextTarget(int destinationFloor) {
		validateFloor(destinationFloor);
		route.setNextTarget(destinationFloor);
	}

	/**
	 * Polls the next queued destination paired with scheduler pickup.
	 *
	 * @return next destination or null when none exists
	 */
	public synchronized Integer pollNextTarget() {
		return route.pollNextTarget();
	}

	/**
	 * Gets the number of pending stop floors.
	 *
	 * @return pending stop count
	 */
	public synchronized int getPendingStopCount() {
		return route.getPendingStopCount();
	}

	/**
	 * Gets the pending stop floors.
	 *
	 * @return pending stop floors
	 */
	public synchronized NavigableSet<Integer> getPendingStops() {
		return route.getPendingStops();
	}

	/**
	 * Gets the assigned destination queue.
	 *
	 * @return assigned destinations
	 */
	public synchronized Deque<Integer> getAssignedDestinations() {
		return route.getAssignedDestinations();
	}

	/**
	 * Gets the pending pickup floors.
	 *
	 * @return pending pickup floors
	 */
	public synchronized Set<Integer> getPendingPickups() {
		return route.getPendingPickups();
	}

	/**
	 * Gets pickup-to-destination mappings.
	 *
	 * @return pickup destination mappings
	 */
	public synchronized Map<Integer, Deque<Integer>> getPickupDestinations() {
		return route.getPickupDestinations();
	}

	/**
	 * Gets pickup passenger count mappings.
	 *
	 * @return pickup passenger count mappings
	 */
	public synchronized Map<Integer, Deque<Integer>> getPickupCapacities() {
		return route.getPickupCapacities();
	}

	/**
	 * Gets passenger drop-off counts by floor.
	 *
	 * @return drop-off counts
	 */
	public synchronized Map<Integer, Integer> getDropoffCounts() {
		return route.getDropoffCounts();
	}

	/**
	 * Checks whether elevator should stop at current floor.
	 *
	 * @return true if current floor is in pending stops; false otherwise
	 */
	public synchronized boolean shouldStopAtCurrentFloor() {
		return route.shouldStopAt(currentFloor);
	}

	/**
	 * Returns the command string used by the view.
	 *
	 * @return command text representing current state
	 */
	public synchronized String getCommand() {
		switch (state) {
			case MOVING:
				return isGoingUp ? "Moving Up" : "Moving Down";
			case STOPPING:
				return "Stopping at " + currentFloor;
			case IDLE:
			default:
				return "Idle";
		}
	}

	/**
	 * Sets current floor value.
	 *
	 * @param currentFloor floor to assign
	 * @throws IllegalArgumentException if floor is out of range
	 */
	public synchronized void setCurrentFloor(int currentFloor) {
		validateFloor(currentFloor);
		this.currentFloor = currentFloor;
	}

	/**
	 * Updates direction to the nearest pending stop relative to current floor.
	 */
	private void updateDirectionIfNeeded() {
		Integer nextAbove = route.higherStopThan(currentFloor);
		Integer nextBelow = route.lowerStopThan(currentFloor);

		if (nextAbove == null && nextBelow != null) {
			isGoingUp = false;
		} else if (nextBelow == null && nextAbove != null) {
			isGoingUp = true;
		} else if (nextAbove != null && nextBelow != null) {
			int upDistance = nextAbove - currentFloor;
			int downDistance = currentFloor - nextBelow;
			isGoingUp = upDistance <= downDistance;
		}
	}

	/**
	 * Activates movement state after stop queue updates.
	 */
	private void activateAfterQueueUpdate() {
		updateDirectionIfNeeded();
		if (state == State.IDLE) {
			setState(State.MOVING);
		}
	}

	private void restoreState(int currentFloor, State state, int people, boolean isGoingUp,
			NavigableSet<Integer> pendingStops, Deque<Integer> assignedDestinations, Set<Integer> pendingPickups,
			Map<Integer, Deque<Integer>> pickupDestinations, Map<Integer, Deque<Integer>> pickupCapacities,
			Map<Integer, Integer> dropoffCounts) {
		this.currentFloor = currentFloor;
		this.state = (state == null) ? State.IDLE : state;
		this.people = people;
		this.isGoingUp = isGoingUp;
		route.restoreState(pendingStops, assignedDestinations, pendingPickups, pickupDestinations, pickupCapacities,
				dropoffCounts);
		activateRestoredWorkIfNeeded();
	}

	private void activateRestoredWorkIfNeeded() {
		if (route.hasPendingWork() && state == State.IDLE) {
			updateDirectionIfNeeded();
			state = State.MOVING;
		}
	}

	/**
	 * Sets elevator state.
	 *
	 * @param state state to assign
	 */
	private void setState(State state) {
		this.state = state;
	}

	/**
	 * Validates that a floor lies within configured range.
	 *
	 * @param floor floor to validate
	 * @throws IllegalArgumentException if floor is out of range
	 */
	private void validateFloor(int floor) {
		if (floor < minFloor || floor > maxFloor) {
			throw new IllegalArgumentException("Floor out of range: " + floor);
		}
	}

	private void validatePassengerCount(int passengerCount) {
		if (passengerCount < 0) {
			throw new IllegalArgumentException("Passenger count cannot be negative: " + passengerCount);
		}
	}
}
