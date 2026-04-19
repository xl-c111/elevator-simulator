# Elevator Simulator

A Java elevator simulator with console control, a Swing-based status view, pluggable scheduling strategies, and persisted building state across runs.

## Highlights

- Pluggable scheduling strategies with interchangeable `LOOK`, `FCFS`, and `SSTF` dispatch behavior
- Persisted building state across runs, including elevator state and pending requests
- Optional Swing UI that disables itself cleanly in headless environments
- Testable lifecycle management without relying on `System.exit(...)`

## What It Does

- Simulates multiple elevators moving through a configured floor range
- Accepts manual requests from the console in `source:destination[:passengerCount]` format
- Supports automatic request generation for demo scenarios
- Applies interchangeable scheduling strategies such as `LOOK`, `FCFS`, and `SSTF`
- Persists building state to `building_state.json` on shutdown and restores it on the next launch
- Separates startup, coordination, validation, messaging, persistence, and views into focused packages

## Tech Stack

- Java 17
- Maven
- JUnit 5
- Mockito
- Log4j 2
- Jackson

## Run Locally

Requirements:

- JDK 17 or newer
- Maven 3.9+

Run the test suite:

```bash
mvn test
```

Run the application:

```bash
mvn exec:java
```

Suggested first commands after startup:

- `3:7`
- `switch`
- `3:7:4`
- `auto -src 2 -dest 7 -time 1000`

Run without the Swing window in a headless environment:

```bash
mvn exec:java -Djava.awt.headless=true
```

Use a custom persisted state file when needed:

```bash
mvn exec:java -Dexec.args="--state-file ./tmp/demo-state.json"
```

If you prefer to run from your IDE, use `com.fdmgroup.elevator.app.Runner` as the main class.

## Configuration

Runtime settings live in `src/main/resources/application.properties`.

Current options include:

- `minFloor`
- `maxFloor`
- `numOfElevators`
- `auto.interval`
- `auto.fixedSource`
- `auto.fixedDestination`

## Commands

Console commands currently supported by the application:

- `help`
- `exit`
- `switch`
- `stop`
- `strategy -look`
- `strategy -fcfs`
- `strategy -sstf`
- `auto -src <floor> -dest <floor> -time <milliseconds>`

Manual requests use:

```text
source:destination[:passengerCount]
```

Examples:

- Basic mode: `3:7`
- Enhanced mode: `3:7` or `3:7:4`

## Project Structure

```text
Elevator Simulator
├── src/main/java/com/fdmgroup/elevator
│   ├── app
│   │   └── Runner.java                    # application entry point
│   ├── config
│   │   └── Config.java                    # runtime configuration
│   ├── commands
│   │   ├── CommandRegistry.java           # CLI help text
│   │   └── InputValidator.java            # request validation
│   ├── controllers
│   │   ├── ApplicationCoordinator.java    # startup / shutdown / wiring
│   │   ├── Scheduler.java                 # request assignment
│   │   ├── ElevatorController.java        # one elevator runtime loop
│   │   ├── ElevatorOutputPublisher.java   # publishes elevator snapshots
│   │   ├── InputController.java           # console command handling
│   │   └── AutoController.java            # demo request generation
│   ├── messaging
│   │   ├── Messages.java                  # in-memory event bus
│   │   └── Event.java                     # event envelope
│   ├── models
│   │   ├── Building.java
│   │   ├── Elevator.java
│   │   └── Route.java
│   ├── persistence
│   │   ├── BuildingStateStore.java
│   │   ├── JacksonBuildingStateStore.java
│   │   └── BuildingStateService.java
│   ├── strategies
│   │   ├── SchedulingStrategy.java
│   │   ├── LOOKAlgorithm.java
│   │   ├── FCFSAlgorithm.java
│   │   └── SSTFAlgorithm.java
│   ├── enums
│   │   ├── ElevatorType.java
│   │   ├── QueueType.java
│   │   ├── State.java
│   │   └── SystemMode.java
│   └── views
│       ├── ConsoleView.java
│       └── FrameView.java
├── src/test/java/com/fdmgroup/elevator
│   ├── commands                           # validation tests
│   ├── controllers                        # controller behavior tests
│   ├── messaging                          # message bus tests
│   ├── models                             # domain model tests
│   └── persistence                        # persistence tests
└── docs
    ├── logic-flow.md
    ├── Request_handling_logic_flow.md
    └── uml/
```

Quick reading guide:

- `controllers` = runtime behavior
- `models` = elevator domain state
- `messaging` = communication between components
- `persistence` = save / restore building state
- `views` = console + Swing UI

## Architecture

`ApplicationCoordinator` acts as the composition root for startup, runtime wiring, shutdown, and persistence handoff.
Requests flow through validation and scheduling before being consumed by individual `ElevatorController` instances.
`Messages` is the in-memory coordination layer between controllers and views, and `FrameView` disables itself automatically in headless environments.

Architecture at a glance:

```text
Runner
  |
  v
Config + BuildingStateService
  |
  v
ApplicationCoordinator
  |-- InputController <-> ConsoleView
  |-- AutoController
  |-- Scheduler
  |-- ElevatorController(s)
  |-- Messages <-> FrameView
  `-- Building / Elevator models
```

Request flow at a glance:

```text
Console / Auto input
        |
        v
InputValidator -> InputController
        |
        v
     Messages
        |
        v
    Scheduler
        |
        v
ElevatorController(s)
        |
        v
Messages -> ConsoleView / FrameView
```

## Package Design

- The former generic `utilities` package was split into `config`, `commands`, `messaging`, and `persistence`.
- Tests mirror the main package structure where that improves clarity.

## Testing

- `mvn test` currently passes across command validation, controllers, models, messaging, persistence, strategies, views, configuration, and runner behavior.
- Coverage includes input parsing, request dispatch, elevator movement, output publishing, shutdown coordination, and save/restore behavior.
- The shutdown path is testable because application lifecycle management no longer depends on `System.exit(...)`.

## Known Limitations

- Passenger count is tracked and displayed, but it is not yet used to make capacity-aware scheduling decisions.
- Console mode still relies on standard blocking terminal input, which limits how gracefully input can be interrupted during shutdown.
- The Swing UI is intended as a simple status view rather than a production-grade interface.

## Documentation

Additional project notes and diagrams are available under `docs/`, including UML, request-flow documents, and a command/input reference.
The full class-level UML is kept under `docs/uml/` rather than embedded here so the README stays focused on quick project evaluation.
