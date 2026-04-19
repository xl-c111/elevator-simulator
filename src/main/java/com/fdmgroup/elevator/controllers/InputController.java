package com.fdmgroup.elevator.controllers;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.enums.SystemMode;
import com.fdmgroup.elevator.commands.CommandRegistry;
import com.fdmgroup.elevator.commands.InputValidator;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Handles console input and translates it into application actions.
 */
public class InputController {

    private Messages messages;
    private ApplicationCoordinator applicationCoordinator;
    private int minFloor;
    private int maxFloor;

    private static final Logger LOGGER = LogManager.getLogger(InputController.class);

    /**
     * Creates an input controller.
     *
     * @param messages shared message bus
     * @param applicationCoordinator application coordinator
     * @param minFloor minimum valid floor
     * @param maxFloor maximum valid floor
     */
    public InputController(Messages messages, ApplicationCoordinator applicationCoordinator,
            int minFloor, int maxFloor) {
        this.messages = messages;
        this.applicationCoordinator = applicationCoordinator;
        this.minFloor = minFloor;
        this.maxFloor = maxFloor;
    }

    /**
     * Processes a single console input.
     *
     * @param input raw user input
     * @return true to continue reading input; false to stop
     */
    public boolean handleInput(String input) {
        input = input.trim().toLowerCase();

        if (input.startsWith("auto")) {
            handleAutoCommand(input);
        } else if (input.equals("switch")) {
            toggleElevatorType();
        } else if (input.startsWith("strategy")) {
            handleStrategyCommand(input);
        } else if (input.equals("help")) {
            CommandRegistry.printFullHelp(applicationCoordinator.getMode(), applicationCoordinator.getElevatorType());
        } else if (input.equals("exit")) {
            applicationCoordinator.shutdown();
            return false;
        } else if (input.equals("stop")) {
            AutoController autoController = applicationCoordinator.getAutoController();
            if (autoController != null) {
                autoController.stop();
            }
            applicationCoordinator.setMode(SystemMode.MANUAL);
        } else {
            handleFloorRequests(input);
        }
        return true;
    }

    private void handleFloorRequests(String input) {
        String[] commands = input.split(",");

        for (String command : commands) {
            command = command.trim();

            if (InputValidator.validate(command, minFloor, maxFloor, applicationCoordinator.getElevatorType())) {
                messages.postMessage(
                        QueueType.INPUT,
                        0,
                        'F',
                        command);
                LOGGER.info("InputController: Posted message to scheduler: {}", command);
            } else {
                LOGGER.warn("Invalid command: {}", command);
            }
        }
    }

    private void handleAutoCommand(String input) {
        String[] parts = input.split(" ");
        Integer src = null;
        Integer dest = null;
        Long interval = null;

        for (int i = 1; i < parts.length; i++) {
            if ("-src".equals(parts[i])) {
                src = Integer.parseInt(parts[++i]);
            } else if ("-dest".equals(parts[i])) {
                dest = Integer.parseInt(parts[++i]);
            } else if ("-time".equals(parts[i])) {
                interval = Long.parseLong(parts[++i]);
            }
        }

        applicationCoordinator.setMode(SystemMode.AUTO);
        applicationCoordinator.getAutoController().start(src, dest, interval);
    }

    private void toggleElevatorType() {
        ElevatorType newType = applicationCoordinator.getElevatorType() == ElevatorType.BASIC
                ? ElevatorType.ENHANCED
                : ElevatorType.BASIC;
        applicationCoordinator.setElevatorType(newType);
        LOGGER.info("Elevator type switched to: {}", newType);
        System.out.println("Elevator type: " + newType);
    }

    private void handleStrategyCommand(String input) {
        String[] parts = input.split(" ");

        if (parts.length < 2) {
            LOGGER.warn("No strategy provided, defaulting to LOOK");
            applicationCoordinator.getScheduler().setSchedulingStrategyByName("LOOK");
            System.out.println("Strategy: LOOK");
            return;
        }

        String strategy = parts[1].toLowerCase();
        if ("-fcfs".equals(strategy)) {
            applicationCoordinator.getScheduler().setSchedulingStrategyByName("FCFS");
            LOGGER.info("Scheduler strategy changed to FCFS");
            System.out.println("Strategy: FCFS");
        } else if ("-sstf".equals(strategy)) {
            applicationCoordinator.getScheduler().setSchedulingStrategyByName("SSTF");
            LOGGER.info("Scheduler strategy changed to SSTF");
            System.out.println("Strategy: SSTF");
        } else if ("-look".equals(strategy)) {
            applicationCoordinator.getScheduler().setSchedulingStrategyByName("LOOK");
            LOGGER.info("Scheduler strategy changed to LOOK");
            System.out.println("Strategy: LOOK");
        } else {
            LOGGER.warn("Unknown strategy {}, defaulting to LOOK", strategy);
            applicationCoordinator.getScheduler().setSchedulingStrategyByName("LOOK");
            System.out.println("Strategy: LOOK");
        }
    }

    /**
     * Gets the current system mode.
     *
     * @return system mode
     */
    public SystemMode getSystemMode() {
        return applicationCoordinator.getMode();
    }

    /**
     * Gets the current elevator type.
     *
     * @return elevator type
     */
    public ElevatorType getElevatorType() {
        return applicationCoordinator.getElevatorType();
    }
}
