package com.fdmgroup.elevator.commands;

import com.fdmgroup.elevator.enums.ElevatorType;

/**
 * Validates manual elevator request input.
 */
public class InputValidator {

	/**
	 * Validates a request string for the current elevator type.
	 *
	 * @param input input command to validate
	 * @param minFloor minimum allowed floor
	 * @param maxFloor maximum allowed floor
	 * @param type current elevator type
	 * @return true when the input is valid
	 */
	public static boolean validate(String input, int minFloor, int maxFloor, ElevatorType type) {

		if (input == null)
			return false;

		input = input.trim();

		// BASIC: 1:2
		if (type == ElevatorType.BASIC && !input.matches("^\\d+:\\d+$"))
			return false;

		// ENHANCED: 1:2 or 1:2:3 where the third value is passenger count
		if (type == ElevatorType.ENHANCED && !input.matches("^\\d+:\\d+(?::\\d+)?$"))
			return false;

		String[] parts = input.split(":");

		int source = Integer.parseInt(parts[0]);
		int destination = Integer.parseInt(parts[1]);

		if (source < minFloor || source > maxFloor)
			return false;

		if (destination < minFloor || destination > maxFloor)
			return false;

		if (source == destination)
			return false;

		// Optional passenger count check for enhanced mode
		if (parts.length == 3) {
			int passengerCount = Integer.parseInt(parts[2]);

			if (passengerCount < 0)
				return false;
		}

		return true;
	}
}
