package com.fdmgroup.elevator.persistence;

import java.io.IOException;

import com.fdmgroup.elevator.models.Building;

/**
 * Persistence boundary for saving and restoring building state.
 */
public interface BuildingStateStore {

    /**
     * Saves building state.
     *
     * @param building building state to save
     * @param filename target filename
     * @throws IOException if saving fails
     */
    void save(Building building, String filename) throws IOException;

    /**
     * Loads building state.
     *
     * @param filename source filename
     * @return loaded building state
     * @throws IOException if loading fails
     */
    Building load(String filename) throws IOException;
}
