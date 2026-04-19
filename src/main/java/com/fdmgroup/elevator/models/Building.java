package com.fdmgroup.elevator.models;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Building state snapshot used by the application and persistence layer.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Building {

    private int minFloor;
    private int maxFloor;
    private int numberOfElevators;

    private List<Elevator> elevators;
    private List<String> pendingRequests;

    /**
     * Creates a building from persisted state.
     *
     * @param minFloor minimum floor
     * @param maxFloor maximum floor
     * @param numberOfElevators number of elevators
     * @param elevators restored elevators
     * @param pendingRequests restored pending requests
     */
    @JsonCreator
    public Building(
            @JsonProperty("minFloor") int minFloor,
            @JsonProperty("maxFloor") int maxFloor,
            @JsonProperty("numberOfElevators") int numberOfElevators,
            @JsonProperty("elevators") List<Elevator> elevators,
            @JsonProperty("pendingRequests") List<String> pendingRequests) {
        this.minFloor = minFloor;
        this.maxFloor = maxFloor;
        this.numberOfElevators = numberOfElevators;
        this.elevators = elevators;
        this.pendingRequests = pendingRequests;
    }

    /**
     * Creates a new building configuration.
     *
     * @param minFloor minimum floor
     * @param maxFloor maximum floor
     * @param numberOfElevators number of elevators
     */
    public Building(int minFloor, int maxFloor, int numberOfElevators) {
        this.minFloor = minFloor;
        this.maxFloor = maxFloor;
        this.numberOfElevators = numberOfElevators;
    }

    /**
     * Gets the minimum floor.
     *
     * @return minimum floor
     */
    public int getMinFloor() {
        return minFloor;
    }

    /**
     * Gets the maximum floor.
     *
     * @return maximum floor
     */
    public int getMaxFloor() {
        return maxFloor;
    }

    /**
     * Gets the configured number of elevators.
     *
     * @return number of elevators
     */
    public int getNumberOfElevators() {
        return numberOfElevators;
    }

    /**
     * Sets the current elevator list.
     *
     * @param elevators elevators to persist
     */
    public void setElevators(List<Elevator> elevators) {
        this.elevators = elevators;
    }

    /**
     * Sets pending requests to persist.
     *
     * @param pendingRequests pending request strings
     */
    public void setPendingRequests(List<String> pendingRequests) {
        this.pendingRequests = pendingRequests;
    }

    /**
     * Gets the current elevators.
     *
     * @return elevators in the building
     */
    public List<Elevator> getElevators() {
        return elevators;
    }

    /**
     * Gets pending requests.
     *
     * @return pending requests
     */
    public List<String> getPendingRequests() {
        return pendingRequests;
    }

}
