package com.fdmgroup.elevator.persistence;

import java.io.IOException;

import com.fdmgroup.elevator.models.Building;

/**
 * Convenience wrapper around the configured building state store.
 */
public class BuildingStateService {
    private static final BuildingStateStore DEFAULT_STORE = new JacksonBuildingStateStore();

    private final BuildingStateStore stateStore;

    /**
     * Creates a building state service using the default store.
     */
    public BuildingStateService() {
        this(DEFAULT_STORE);
    }

    /**
     * Creates a building state service using the provided store.
     *
     * @param stateStore building state store
     */
    public BuildingStateService(BuildingStateStore stateStore) {
        this.stateStore = stateStore;
    }

    /**
     * Saves building state with the default store.
     *
     * @param building building state to save
     * @param filename target filename
     * @throws IOException if saving fails
     */
    public static void saveBuilding(Building building, String filename) throws IOException {
        DEFAULT_STORE.save(building, filename);
    }

    /**
     * Loads building state with the default store.
     *
     * @param filename source filename
     * @return loaded building state
     * @throws IOException if loading fails
     */
    public static Building loadBuilding(String filename) throws IOException {
        return DEFAULT_STORE.load(filename);
    }

    /**
     * Saves building state.
     *
     * @param building building state to save
     * @param filename target filename
     * @throws IOException if saving fails
     */
    public void save(Building building, String filename) throws IOException {
        stateStore.save(building, filename);
    }

    /**
     * Loads building state.
     *
     * @param filename source filename
     * @return loaded building state
     * @throws IOException if loading fails
     */
    public Building load(String filename) throws IOException {
        return stateStore.load(filename);
    }
}
