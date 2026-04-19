# Command and Input Reference

This document describes the user-facing command contract for the Elevator Simulator.
It is intended as a quick reference for running and interacting with the application.

## 1. Manual Request Format

Manual elevator requests use the following format:

```text
source:destination[:passengerCount]
```

### Rules

- `source` must be within the configured floor range.
- `destination` must be within the configured floor range.
- `source` and `destination` cannot be the same.
- `passengerCount` is optional.
- `passengerCount` must be `0` or greater when provided.

### Examples

- `3:7`
- `1:9`
- `3:7:4`
- `2:8:12`

### Mode-specific behavior

- In `BASIC` mode, only `source:destination` is accepted.
- In `ENHANCED` mode, both `source:destination` and `source:destination:passengerCount` are accepted.

## 2. Console Commands

### `help`

Displays the available commands for the current mode.

### `exit`

Triggers application shutdown and persists the current building state.

### `switch`

Toggles elevator request mode:

- `BASIC`
- `ENHANCED`

### `stop`

Stops automatic request generation and returns the application to manual mode.

### `strategy -look`

Sets the scheduler strategy to `LOOK`.

### `strategy -fcfs`

Sets the scheduler strategy to `FCFS`.

### `strategy -sstf`

Sets the scheduler strategy to `SSTF`.

### `auto -src <floor> -dest <floor> -time <milliseconds>`

Starts automatic request generation.

All parameters are optional:

- `-src <floor>` sets a fixed source floor
- `-dest <floor>` sets a fixed destination floor
- `-time <milliseconds>` sets the request interval

### Example

```text
auto -src 2 -dest 7 -time 1000
```

This starts auto mode and generates requests roughly every second from floor `2` to floor `7`.

## 3. Auto Mode Behavior

When auto mode is active:

- requests are generated automatically
- each generated request includes a passenger count
- the application remains in auto mode until `stop` is entered

If fixed source or destination values are not provided, valid floors are selected automatically.

## 4. Configuration-Driven Limits

The following settings affect validation and runtime behavior:

- `minFloor`
- `maxFloor`
- `numOfElevators`
- `auto.interval`
- `auto.fixedSource`
- `auto.fixedDestination`

These values are loaded from:

```text
src/main/resources/application.properties
```

## 5. Persistence Behavior

On shutdown, the application saves:

- elevator state
- pending requests
- building configuration state

By default, state is written to:

```text
building_state.json
```

You can override the state file path at runtime:

```bash
mvn exec:java -Dexec.args="--state-file ./tmp/demo-state.json"
```

## 6. Notes

- Passenger count is tracked and displayed, but scheduling is not yet capacity-aware.
- Console mode still depends on standard blocking terminal input behavior.
- The Swing UI is intended as a lightweight runtime status view.
