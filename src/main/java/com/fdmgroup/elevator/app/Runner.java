package com.fdmgroup.elevator.app;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.controllers.ApplicationCoordinator;
import com.fdmgroup.elevator.models.Building;
import com.fdmgroup.elevator.config.Config;
import com.fdmgroup.elevator.persistence.BuildingStateService;

/**
 * Application entry point for the elevator simulator.
 */
public class Runner {
    private static final Logger LOGGER = LogManager.getLogger(Runner.class);
    private static final String STATE_FILE = "building_state.json";
    private static final String STATE_FILE_OPTION = "--state-file";
    private static final String STATE_FILE_PROPERTY = "elevator.state.file";

    /**
     * Starts the application.
     *
     * @param args optional command-line arguments
     */
    public static void main(String[] args) {
        Path statePath = resolveStatePath(args);
        Config config = new Config();

        ApplicationCoordinator applicationCoordinator = loadCoordinator(config, statePath);
        applicationCoordinator.start();
    }

    private static ApplicationCoordinator loadCoordinator(Config config, Path statePath) {
        File stateFile = statePath.toFile();
        if (stateFile.exists()) {
            try {
                Building loadedBuilding = BuildingStateService.loadBuilding(statePath.toString());
                System.out.println("Restored state from " + statePath);
                return new ApplicationCoordinator(config, loadedBuilding, statePath.toString());
            } catch (IOException e) {
                LOGGER.warn("Saved state found but could not be loaded. Starting fresh configuration.", e);
                System.out.println("Saved state could not be restored. Starting fresh.");
            }
        } else {
            System.out.println("Starting fresh.");
        }
        return new ApplicationCoordinator(config, null, statePath.toString());
    }

    private static Path resolveStatePath(String[] args) {
        String configuredPath = System.getProperty(STATE_FILE_PROPERTY);
        if (configuredPath == null || configuredPath.isBlank()) {
            configuredPath = parseStateFileArgument(args);
        }
        String stateFilePath = configuredPath == null || configuredPath.isBlank() ? STATE_FILE : configuredPath;
        return Paths.get(stateFilePath).toAbsolutePath().normalize();
    }

    private static String parseStateFileArgument(String[] args) {
        if (args == null) {
            return null;
        }
        for (int i = 0; i < args.length; i++) {
            String argument = args[i];
            if (argument == null || argument.isBlank()) {
                continue;
            }
            if (argument.startsWith(STATE_FILE_OPTION + "=")) {
                return argument.substring((STATE_FILE_OPTION + "=").length()).trim();
            }
            if (Objects.equals(argument, STATE_FILE_OPTION) && i + 1 < args.length) {
                return args[i + 1];
            }
        }
        return null;
    }
}
