package com.fdmgroup.elevator.controllers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import com.fdmgroup.elevator.enums.ElevatorType;
import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Tests controller command behavior
 */

@ExtendWith(MockitoExtension.class)
class InputControllerTest {

	InputController inputController;
    Messages messages;

	int minFloor = 1;
	int maxFloor = 10;

	@Mock
	ApplicationCoordinator applicationCoordinatorMock;

	@BeforeEach
	void setup() {
        messages = new Messages();
		inputController = new InputController(messages, applicationCoordinatorMock, minFloor, maxFloor);
	}

	// Test program switches when "switch" command is given
	@Test
	void test_run_method_when_switch_is_input_switches() {

		when(applicationCoordinatorMock.getElevatorType()).thenReturn(ElevatorType.BASIC);

		boolean shouldContinue = inputController.handleInput("switch");

		assertTrue(shouldContinue);
		verify(applicationCoordinatorMock).setElevatorType(ElevatorType.ENHANCED);
	}

    @Test
    void handleInput_whenBasicRequestIsValid_postsMessageToSchedulerQueue() {
        when(applicationCoordinatorMock.getElevatorType()).thenReturn(ElevatorType.BASIC);

        boolean shouldContinue = inputController.handleInput("2:8");

        assertTrue(shouldContinue);
        assertEquals("2:8", messages.getMessage(QueueType.INPUT, 0, 'F', true));
    }

    @Test
    void handleInput_whenEnhancedRequestUsesPassengerCount_acceptsAndPostsMessage() {
        when(applicationCoordinatorMock.getElevatorType()).thenReturn(ElevatorType.ENHANCED);

        boolean shouldContinue = inputController.handleInput("1:8:12");

        assertTrue(shouldContinue);
        assertEquals("1:8:12", messages.getMessage(QueueType.INPUT, 0, 'F', true));
    }

    @Test
    void handleInput_whenCommandIsInvalid_doesNotPostMessage() {
        when(applicationCoordinatorMock.getElevatorType()).thenReturn(ElevatorType.BASIC);

        boolean shouldContinue = inputController.handleInput("2:2");

        assertTrue(shouldContinue);
        assertEquals(0, messages.getEventSize(QueueType.INPUT));
    }

	// Test program exits when "exit" command is given
	@Test
	void test_run_method_when_input_is_exit() {

		boolean shouldContinue = inputController.handleInput("exit");

		assertFalse(shouldContinue);
		verify(applicationCoordinatorMock).shutdown();
	}

	// Test program stops auto mode and returns to manual when "stop" command is
	// given
	@Test
	void test_run_method_when_input_is_stop_to_stop_auto_mode() {

		boolean shouldContinue = inputController.handleInput("stop");

		assertTrue(shouldContinue);
		verify(applicationCoordinatorMock).getAutoController();
	}

}
