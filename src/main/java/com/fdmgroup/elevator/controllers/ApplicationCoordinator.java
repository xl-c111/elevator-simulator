package com.fdmgroup.elevator.controllers;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.enums.SystemMode;
import com.fdmgroup.elevator.models.Building;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.strategies.LOOKAlgorithm;
import com.fdmgroup.elevator.config.Config;
import com.fdmgroup.elevator.messaging.Messages;
import com.fdmgroup.elevator.persistence.BuildingStateService;
import com.fdmgroup.elevator.views.ConsoleView;
import com.fdmgroup.elevator.views.FrameView;

/**
 * Coordinates application startup, runtime wiring, and shutdown.
 */
public class ApplicationCoordinator {
    private static final Logger LOGGER = LogManager.getLogger(ApplicationCoordinator.class);
    private static final String DEFAULT_STATE_FILE = "building_state.json";
    private static final long THREAD_JOIN_TIMEOUT_MS = 1500L;

    private Building building;
    private List<Elevator> elevators;
    private Messages messages;
    private Scheduler scheduler;
    private FrameView frameView;
    private InputController inputController;
    private ConsoleView consoleView;
    private AutoController autoController;
    private final String stateFilePath;

    private SystemMode mode = SystemMode.MANUAL;
    private ElevatorType elevatorType = ElevatorType.BASIC;
    private volatile boolean shutdownRequested;

    private List<Thread> threads = new ArrayList<>();

    /**
     * Creates a coordinator using the default state file path.
     *
     * @param config runtime configuration
     * @param building restored building state, or {@code null} for a fresh start
     */
    public ApplicationCoordinator(Config config, Building building) {
        this(config, building, DEFAULT_STATE_FILE);
    }

    /**
     * Creates a coordinator for the application runtime.
     *
     * @param config runtime configuration
     * @param building restored building state, or {@code null} for a fresh start
     * @param stateFilePath state file path used on shutdown
     */
    public ApplicationCoordinator(Config config, Building building, String stateFilePath) {
        int minFloor = config.getMinFloor();
        int maxFloor = config.getMaxFloor();
        int numOfElevators = config.getNumOfElevators();
        this.stateFilePath = stateFilePath == null || stateFilePath.isBlank() ? DEFAULT_STATE_FILE : stateFilePath;

        if (building != null) {
            this.building = building;
        } else {
            this.building = new Building(minFloor, maxFloor, numOfElevators);
        }

        if (building != null && building.getElevators() != null) {
            this.elevators = new ArrayList<>(building.getElevators());
        } else {
            this.elevators = new ArrayList<>();
            for (int i = 1; i <= numOfElevators; i++) {
                elevators.add(new Elevator(i, minFloor, maxFloor));
            }
        }

        this.messages = new Messages();
        this.scheduler = new Scheduler(messages, elevators);
        scheduler.setSchedulingStrategy(new LOOKAlgorithm());

        this.inputController = new InputController(messages, this, minFloor, maxFloor);
        this.consoleView = new ConsoleView(inputController);
        this.autoController = new AutoController(messages, config);

        if (!GraphicsEnvironment.isHeadless()) {
            this.frameView = new FrameView("Moving Elevators", minFloor, maxFloor, numOfElevators, messages,
                    this::shutdown);
        } else {
            LOGGER.info("Headless environment detected. GUI disabled.");
        }
    }

    /**
     * Starts the scheduler, elevator controllers, console view, and optional GUI.
     */
    public void start() {
        Thread schedulerThread = new Thread(scheduler, "Scheduler");
        schedulerThread.start();
        threads.add(schedulerThread);

        for (Elevator elevator : elevators) {
            Thread elevatorThread = new Thread(new ElevatorController(elevator, messages),
                    "Elevator-" + elevator.getId());
            elevatorThread.start();
            threads.add(elevatorThread);
        }

        Thread consoleThread = new Thread(consoleView, "ConsoleView");
        consoleThread.start();
        threads.add(consoleThread);

        if (frameView != null) {
            frameView.run();
        }
    }

    /**
     * Stops running components and persists the current building state.
     *
     * @return true when threads stopped and state was saved successfully
     */
    public synchronized boolean shutdown() {
        if (shutdownRequested) {
            LOGGER.info("Shutdown already in progress.");
            return false;
        }
        shutdownRequested = true;

        if (autoController != null) {
            autoController.stop();
        }

        if (frameView != null) {
            frameView.close();
        }

        interruptThreads();
        boolean threadsStopped = awaitThreadShutdown();

        building.setElevators(elevators);
        building.setPendingRequests(messages.getAllMessages(QueueType.INPUT, 0, 'F', false));

        boolean stateSaved = false;
        try {
            BuildingStateService.saveBuilding(building, stateFilePath);
            LOGGER.info("Building state saved successfully to {}", stateFilePath);
            System.out.println("State saved to " + stateFilePath);
            stateSaved = true;
        } catch (IOException e) {
            LOGGER.error("Error saving building state to {}", stateFilePath, e);
            System.out.println("Failed to save state to " + stateFilePath);
        }

        return threadsStopped && stateSaved;
    }

    private void interruptThreads() {
        Thread currentThread = Thread.currentThread();
        for (Thread thread : threads) {
            if (thread != null && thread.isAlive() && thread != currentThread) {
                thread.interrupt();
            }
        }
    }

    private boolean awaitThreadShutdown() {
        boolean allStopped = true;
        Thread currentThread = Thread.currentThread();
        for (Thread thread : threads) {
            if (thread == null || thread == currentThread) {
                continue;
            }
            try {
                thread.join(THREAD_JOIN_TIMEOUT_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                allStopped = false;
                break;
            }
            if (thread.isAlive()) {
                allStopped = false;
                LOGGER.warn("Thread {} did not stop within {}ms", thread.getName(), THREAD_JOIN_TIMEOUT_MS);
            }
        }
        return allStopped;
    }

    /**
     * Gets the current building state.
     *
     * @return building state
     */
    public Building getBuilding() {
        return building;
    }

    /**
     * Gets the managed elevators.
     *
     * @return elevators managed by the application
     */
    public List<Elevator> getElevators() {
        return elevators;
    }

    /**
     * Gets the shared message bus.
     *
     * @return message bus
     */
    public Messages getMessages() {
        return messages;
    }

    /**
     * Gets the auto controller.
     *
     * @return auto controller
     */
    public AutoController getAutoController() {
        return autoController;
    }

    /**
     * Gets the scheduler.
     *
     * @return scheduler
     */
    public Scheduler getScheduler() {
        return scheduler;
    }

    /**
     * Gets the current system mode.
     *
     * @return system mode
     */
    public SystemMode getMode() {
        return mode;
    }

    /**
     * Sets the current system mode.
     *
     * @param mode new system mode
     */
    public void setMode(SystemMode mode) {
        this.mode = mode;
    }

    /**
     * Gets the current elevator type.
     *
     * @return elevator type
     */
    public ElevatorType getElevatorType() {
        return elevatorType;
    }

    /**
     * Sets the current elevator type.
     *
     * @param elevatorType new elevator type
     */
    public void setElevatorType(ElevatorType elevatorType) {
        this.elevatorType = elevatorType;
    }
}
