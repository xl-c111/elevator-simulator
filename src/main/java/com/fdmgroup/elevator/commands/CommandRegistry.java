package com.fdmgroup.elevator.commands;

import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.SystemMode;

/**
 * Prints available console commands for the current application state.
 */
public class CommandRegistry {

    /**
     * Prints a short command summary.
     *
     * @param mode current system mode
     * @param type current elevator type
     */
    public static void printQuickHints(SystemMode mode, ElevatorType type) {

        StringBuilder commands = new StringBuilder("Commands: help | exit | switch | strategy");

        if (mode == SystemMode.MANUAL) {
            commands.append(" | auto");
        } else {
            commands.append(" | stop");
        }

        System.out.println(commands);
    }

    /**
     * Prints the full help text.
     *
     * @param mode current system mode
     * @param type current elevator type
     */
    public static void printFullHelp(SystemMode mode, ElevatorType type) {
        System.out.println("Available commands:");
        System.out.println("help - Show all commands");
        System.out.println("exit - Exit program");
        System.out.println("switch - Toggle elevator type between BASIC and ENHANCED");
        System.out.println(
                "strategy {-fcfs | -sstf | -look} - Change scheduler algorithm. Defaults to LOOK if no parameter is given.");

        if (mode == SystemMode.MANUAL) {
            System.out.println(
                    "auto {-src x} {-dest y} {-time z} - Start automatic mode with optional source, destination, and interval in milliseconds.");
        } else {
            System.out.println("stop - Stop automatic mode");
        }

        if (type == ElevatorType.BASIC) {
            System.out.println("To request an elevator: source:destination (e.g., 3:7)");
        } else {
            System.out.println(
                    "To request an elevator: source:destination[:passengerCount] (e.g., 3:7 or 3:7:4)");
        }
    }
}
