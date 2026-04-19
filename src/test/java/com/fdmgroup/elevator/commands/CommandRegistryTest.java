package com.fdmgroup.elevator.commands;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.SystemMode;

class CommandRegistryTest {

    private PrintStream originalOut;
    private ByteArrayOutputStream output;

    @BeforeEach
    void setUp() {
        originalOut = System.out;
        output = new ByteArrayOutputStream();
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    @Test
    void printQuickHints_inManualMode_includesAutoCommand() {
        CommandRegistry.printQuickHints(SystemMode.MANUAL, ElevatorType.BASIC);

        assertTrue(output.toString(StandardCharsets.UTF_8).contains("auto"));
    }

    @Test
    void printQuickHints_inAutoMode_includesStopCommand() {
        CommandRegistry.printQuickHints(SystemMode.AUTO, ElevatorType.BASIC);

        String printed = output.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("stop"));
    }

    @Test
    void printFullHelp_inEnhancedMode_showsPassengerCountSyntax() {
        CommandRegistry.printFullHelp(SystemMode.MANUAL, ElevatorType.ENHANCED);

        String printed = output.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("source:destination[:passengerCount]"));
        assertTrue(printed.contains("strategy {-fcfs | -sstf | -look}"));
    }
}
