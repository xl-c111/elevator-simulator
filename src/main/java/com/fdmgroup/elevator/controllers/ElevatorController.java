package com.fdmgroup.elevator.controllers;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.messaging.Messages;
import com.fdmgroup.elevator.enums.QueueType;

/**
 * Controls a single elevator. Handles message processing, movement, stopping
 * logic, and publishing elevator state updates.
 * 
 */
public class ElevatorController implements Runnable {

	private static final Logger LOGGER = LogManager.getLogger(ElevatorController.class);
	private static final long TRAVEL_TIME_MS = 1000L;
	private static final long DOOR_TIME_MS = 1000L;
	private static final long IDLE_POLL_MS = 100L;
	private static final long TARGET_WAIT_TIMEOUT_MS = 2000L;
	private static final long TARGET_WAIT_POLL_MS = 20L;

	private final Elevator model;
	private final Messages messages;
	private final ElevatorOutputPublisher outputPublisher;
	private volatile boolean running = true;

	/**
	 * Creates a controller for a specific elevator.
	 *
	 * @param model    the elevator model representing state and logic
	 * @param messages the messaging system for communication with scheduler and
	 *                 output
	 */
	public ElevatorController(Elevator model, Messages messages) {
		this(model, messages, new ElevatorOutputPublisher(messages));
	}

	ElevatorController(Elevator model, Messages messages, ElevatorOutputPublisher outputPublisher) {
		this.model = model;
		this.messages = messages;
		this.outputPublisher = outputPublisher;
	}

	/**
	 * Main control loop of the elevator. Continuously processes messages, updates
	 * movement, handles stops, and publishes state.
	 */
	@Override
	public void run() {
		publishSnapshot();
		while (running && !Thread.currentThread().isInterrupted()) {
			try {
				// 1. the controller processes messages from the scheduler
				processSchedulerMessages();

				// 8. if no pending work, stay idle, publish snapshot, and poll again
				if (!model.hasPendingWork()) {
					model.markIdle();
					publishSnapshot();
					Thread.sleep(IDLE_POLL_MS);
					continue;
				}

				// 9. if pending work and should stop at current floor, handle stop
				if (handleStopIfNeeded()) {
					continue;
				}

				// 10. otherwise, move one floor, publish snapshot, and wait travel time
				int from = model.getCurrentFloor();
				model.stepOneFloor();
				int to = model.getCurrentFloor();
				if (from != to) {
					LOGGER.info("Elevator {} moved {} -> {}", model.getId(), from, to);
				}

				publishSnapshot();
				Thread.sleep(TRAVEL_TIME_MS);
				handleStopIfNeeded();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			} catch (RuntimeException e) {
				LOGGER.error("Elevator {} controller error", model.getId(), e);
				publishInfo("Controller error: " + e.getMessage());
			}
		}

		model.markIdle();
		publishSnapshot();
	}

	/**
	 * Processes all pending scheduler messages for this elevator.
	 */
	private void processSchedulerMessages() {
		while (true) {
			// 2. consume all pending pickup messages ('M') for this elevator
			String msg = messages.getMessage(QueueType.INPUT, model.getId(), 'M', true);
			if (msg == null) {
				break;
			}
			// 3. for each pickup message, process pickup flow and pair destination
			processPickup(msg);
		}

		if (messages.getMessage(QueueType.INPUT, model.getId(), 'E', true) != null) {
			running = false;
			model.markIdle();
		}
	}

	/**
	 * Processes a pickup request message.
	 *
	 * @param pickupMessage the raw pickup message containing source floor
	 *                      information
	 */
	private void processPickup(String pickupMessage) {
		// 4. parse the pickup floor from the incoming scheduler message
		Integer sourceFloor = parseFloor(pickupMessage);
		Integer passengerCount = parsePassengerCount(pickupMessage);
		Integer destinationFloor = null;
		try {
			if (sourceFloor == null) {
				publishInfo("Invalid pickup floor: " + pickupMessage);
				return;
			}
			if (passengerCount == null) {
				publishInfo("Invalid passenger count: " + pickupMessage);
				return;
			}

			// 5. wait for the assigned destination from the model queue (timeout: 2s)
			destinationFloor = waitForAssignedDestination();
			if (destinationFloor == null) {
				publishInfo("Missing destination for pickup: " + sourceFloor);
				return;
			}

			// 6. add the external request (pickup + destination) into the model
			model.addExternalRequest(sourceFloor, destinationFloor, passengerCount);
			// 7. publish confirmation to OUTPUT queue that the request is queued
			outputPublisher.publishQueued(model, sourceFloor, destinationFloor);
		} catch (IllegalArgumentException ex) {
			publishInfo("Invalid request " + sourceFloor + ":" + destinationFloor);
		} finally {
			model.consumeReservedAssignment();
		}
	}

	/**
	 * Parses a floor number from a message string.
	 *
	 * @param value the input string
	 * @return the parsed floor number, or null if invalid
	 */
	private Integer parseFloor(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		int split = value.indexOf(':');
		String floorText = split >= 0 ? value.substring(0, split) : value;
		try {
			return Integer.parseInt(floorText.trim());
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private Integer parsePassengerCount(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		int split = value.indexOf(':');
		if (split < 0) {
			return 0;
		}
		try {
			return Integer.parseInt(value.substring(split + 1).trim());
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	/**
	 * Waits for the next assigned destination within a timeout.
	 *
	 * @return the next destination floor, or null if none available
	 */
	private Integer waitForAssignedDestination() {
		long deadline = System.currentTimeMillis() + TARGET_WAIT_TIMEOUT_MS;
		while (System.currentTimeMillis() <= deadline) {
			Integer destination = model.pollNextTarget();
			if (destination != null) {
				return destination;
			}
			try {
				Thread.sleep(TARGET_WAIT_POLL_MS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return null;
			}
		}
		return null;
	}

	/**
	 * Handles stopping behavior when reaching a target floor, including door
	 * operations and state updates.
	 */
	private boolean handleStopIfNeeded() throws InterruptedException {
		if (!model.shouldStopAtCurrentFloor()) {
			return false;
		}
		model.markStopping();
		publishSnapshot();
		Thread.sleep(DOOR_TIME_MS);

		model.consumeStopAtCurrentFloor();
		if (model.hasPendingWork()) {
			model.markMoving();
		} else {
			model.markIdle();
		}
		publishSnapshot();
		return true;
	}

	/**
	 * Publishes a snapshot of the current elevator state.
	 */
	private void publishSnapshot() {
		outputPublisher.publishSnapshot(model);
	}

	/**
	 * Publishes an informational message to the output queue.
	 *
	 * @param info the message content
	 */
	private void publishInfo(String info) {
		outputPublisher.publishInfo(model, info);
	}
}
