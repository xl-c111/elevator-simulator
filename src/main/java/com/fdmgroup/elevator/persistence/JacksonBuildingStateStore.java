package com.fdmgroup.elevator.persistence;

import java.io.File;
import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fdmgroup.elevator.models.Building;

/**
 * Jackson-backed implementation of building state persistence.
 */
public class JacksonBuildingStateStore implements BuildingStateStore {

    private final ObjectMapper mapper;

    /**
     * Creates a store backed by a default Jackson mapper.
     */
    public JacksonBuildingStateStore() {
        this(new ObjectMapper());
    }

    /**
     * Creates a store backed by the provided Jackson mapper.
     *
     * @param mapper object mapper used for serialization
     */
    public JacksonBuildingStateStore(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Saves building state to a file.
     *
     * @param building building state to save
     * @param filename target filename
     * @throws IOException if saving fails
     */
    @Override
    public void save(Building building, String filename) throws IOException {
        mapper.writeValue(new File(filename), building);
    }

    /**
     * Loads building state from a file.
     *
     * @param filename source filename
     * @return loaded building state
     * @throws IOException if loading fails
     */
    @Override
    public Building load(String filename) throws IOException {
        return mapper.readValue(new File(filename), Building.class);
    }
}
