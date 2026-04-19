package com.fdmgroup.elevator.views;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fdmgroup.elevator.controllers.InputController;
import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.SystemMode;

@ExtendWith(MockitoExtension.class)
class ConsoleViewTest {

    private InputStream originalIn;

    @Mock
    private InputController controller;

    @BeforeEach
    void setUp() {
        originalIn = System.in;
    }

    @AfterEach
    void tearDown() {
        System.setIn(originalIn);
    }

    @Test
    void run_readsInputAndDelegatesToController() {
        System.setIn(new ByteArrayInputStream("exit\n".getBytes(StandardCharsets.UTF_8)));
        when(controller.getSystemMode()).thenReturn(SystemMode.MANUAL);
        when(controller.getElevatorType()).thenReturn(ElevatorType.BASIC);
        when(controller.handleInput("exit")).thenReturn(false);

        ConsoleView view = new ConsoleView(controller);
        view.run();

        verify(controller).handleInput("exit");
    }
}
