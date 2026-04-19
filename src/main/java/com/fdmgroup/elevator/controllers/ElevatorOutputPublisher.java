package com.fdmgroup.elevator.controllers;

import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Publishes elevator output events without embedding queue details in the
 * controller flow.
 */
public class ElevatorOutputPublisher {

    private final Messages messages;

    /**
     * Creates a publisher that writes elevator output to the shared message bus.
     *
     * @param messages shared message bus used by controllers and views
     */
    public ElevatorOutputPublisher(Messages messages) {
        this.messages = messages;
    }

    /**
     * Publishes a full elevator snapshot for the current cycle.
     * The snapshot includes floor, command text, passenger count, state, and a
     * short direction/state label for the UI.
     *
     * @param model elevator model to read state from
     */
    public void publishSnapshot(Elevator model) {
        messages.postMessage(QueueType.OUTPUT, model.getId(), 'F', model.getCurrentFloor());
        messages.postMessage(QueueType.OUTPUT, model.getId(), 'C', model.getCommand());
        messages.postMessage(QueueType.OUTPUT, model.getId(), 'P', model.getPeople());
        messages.postMessage(QueueType.OUTPUT, model.getId(), 'S', model.getState().ordinal());
        publishInfo(model, getDirectionLabel(model));
    }

    /**
     * Publishes a command message confirming that a pickup/destination request has
     * been queued for the elevator.
     *
     * @param model            elevator receiving the request
     * @param sourceFloor      pickup floor
     * @param destinationFloor destination floor
     */
    public void publishQueued(Elevator model, int sourceFloor, int destinationFloor) {
        messages.postMessage(QueueType.OUTPUT, model.getId(), 'C', "Queued " + sourceFloor + ":" + destinationFloor);
    }

    /**
     * Publishes an informational message for the given elevator.
     *
     * @param model elevator that the info relates to
     * @param info  informational text to publish
     */
    public void publishInfo(Elevator model, String info) {
        messages.postMessage(QueueType.OUTPUT, model.getId(), 'I', info);
    }

    /**
     * Builds the short status label used by the UI info channel.
     *
     * @param model elevator model to inspect
     * @return {@code Up}, {@code Down}, {@code Stopping}, or {@code Idle}
     */
    private String getDirectionLabel(Elevator model) {
        switch (model.getState()) {
            case MOVING:
                return model.isGoingUp() ? "Up" : "Down";
            case STOPPING:
                return "Stopping";
            case IDLE:
            default:
                return "Idle";
        }
    }
}
