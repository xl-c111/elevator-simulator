package com.fdmgroup.elevator.views;

import java.util.Scanner;

import com.fdmgroup.elevator.controllers.InputController;
import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.SystemMode;
import com.fdmgroup.elevator.commands.CommandRegistry;

/**
 * Console-based view that reads commands from standard input.
 */
public class ConsoleView implements Runnable {

    private InputController controller;
    private Scanner scanner;

    /**
     * Creates a console view.
     *
     * @param controller input controller used to process commands
     */
    public ConsoleView(InputController controller) {
        this.controller = controller;
        this.scanner = new Scanner(System.in);
    }

    /**
     * Runs the console input loop.
     */
    @Override
    public void run() {

        SystemMode mode = controller.getSystemMode();
        ElevatorType type = controller.getElevatorType();

        CommandRegistry.printFullHelp(mode, type);

        while (scanner.hasNextLine()) {

            CommandRegistry.printQuickHints(
                controller.getSystemMode(),
                controller.getElevatorType()
            );

            System.out.print("> ");

            String input = scanner.nextLine().trim().toLowerCase();

            if (!controller.handleInput(input)) {
                break;
            }
        }
    }
}
