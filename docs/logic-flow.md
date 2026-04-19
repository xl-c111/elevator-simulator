# Elevator Project Logic Flow

This document describes the current runtime flow of the Elevator Simulator at a system level.
It reflects the latest structure of the project, including `ApplicationCoordinator`, the typed `Messages` bus, persistence via `BuildingStateService`, and the current shutdown behavior.

## 1. System Overview

The application is a multi-threaded elevator simulation built around a shared in-memory message bus.

Core runtime components are:

- `Runner`: application bootstrap and state-path resolution
- `Config`: runtime configuration loader
- `ApplicationCoordinator`: composition root and lifecycle coordinator
- `ConsoleView`: console input loop
- `InputController`: command handling and request submission
- `AutoController`: automatic request generation
- `Scheduler`: request assignment using a pluggable strategy
- `ElevatorController` (one per elevator): movement and stop processing
- `ElevatorOutputPublisher`: publishes elevator snapshots to the output queue
- `FrameView`: optional Swing view for runtime status
- `Messages`: synchronized in-memory coordination layer
- `BuildingStateService`: save/load facade for persisted building state

The application is not backed by an external message broker.
All component coordination happens through the shared `Messages` object and direct model updates where appropriate.

## 2. Startup Flow

### 2.1 Runner bootstrap

`Runner.main()` performs these steps:

1. resolves the state file path from:
- `-Delevator.state.file=...`
- `--state-file ...`
- or the default `building_state.json`
2. loads runtime configuration from the classpath
3. attempts to restore saved building state
4. creates `ApplicationCoordinator`
5. starts the application runtime

### 2.2 Application composition

`ApplicationCoordinator` builds the runtime in this order:

1. `Building`
2. `List<Elevator>`
3. shared `Messages`
4. `Scheduler`
5. `InputController`
6. `ConsoleView`
7. `AutoController`
8. optional `FrameView` when not in a headless environment

### 2.3 Thread startup

`ApplicationCoordinator.start()` starts:

1. one `Scheduler` thread
2. one `ElevatorController` thread per elevator
3. one `ConsoleView` thread
4. the optional Swing UI through `FrameView.run()`

All non-UI worker threads are tracked for coordinated shutdown.

## 3. Communication Model

## 3.1 Messages structure

`Messages` stores typed queues in an `EnumMap<QueueType, Deque<Event>>`.

Current queues are:

- `INPUT`
- `OUTPUT`

All public queue access methods are synchronized.

## 3.2 Event structure

Each `Event` contains:

- `id`: receiver or owner identifier
- `type`: one-character event code
- either `message` or `object` as payload

## 3.3 Routing conventions

Messages are retrieved using:

- `queueType`
- `id`
- `eventType`
- `remove`

`remove=false` means peek-like behavior.
`remove=true` means consume-on-read behavior.

## 3.4 Current message conventions

### INPUT queue

- `id=0`, `type='F'`, `message="source:destination[:passengerCount]"`
  - floor request for the scheduler
- `id=<elevatorId>`, `type='M'`, `message="source:passengerCount"`
  - pickup assignment for one elevator controller
- `id=<elevatorId>`, `type='E'`
  - optional stop signal supported by `ElevatorController`, though normal shutdown currently uses thread interruption

### OUTPUT queue

Published mainly by `ElevatorOutputPublisher`:

- `type='F'`: current floor
- `type='C'`: command or queued status text
- `type='P'`: passenger count
- `type='S'`: state ordinal
- `type='I'`: short info/status label

Consumed mainly by `FrameView`.

## 4. Request Lifecycle

This is the standard path for a request such as `1:4` or `1:4:3`.

### 4.1 Input phase

1. the user enters input in `ConsoleView`
2. `InputController.handleInput(...)` decides whether it is:
- a manual request
- a control command
- an auto-mode command
3. manual requests are validated through `InputValidator`
4. valid requests are posted to:
- `INPUT`, `id=0`, `type='F'`

### 4.2 Scheduler phase

The scheduler loop:

1. peeks the next floor request from `INPUT`
2. parses source, destination, and optional passenger count
3. selects an elevator using the configured `SchedulingStrategy`
4. if an elevator is selected:
- consumes the original request
- reserves one assignment on the elevator
- posts `INPUT(id=elevatorId, type='M', message="source:passengerCount")`
- sets the destination on the elevator model with `setNextTarget(...)`

If no elevator is assigned, the request remains queued for the next cycle.

### 4.3 Elevator controller phase

Each `ElevatorController`:

1. consumes pending `M` messages for its elevator
2. parses pickup floor and passenger count
3. waits briefly for the paired destination from `pollNextTarget()`
4. adds the external request to the elevator model
5. publishes a queued confirmation
6. continues its movement loop:
- idle if no work exists
- stop if the current floor is a target
- otherwise move one floor and publish a new snapshot

### 4.4 Elevator model phase

The `Elevator` model uses `Route` to track:

- pending stops
- pending pickups
- pickup-to-destination mappings
- pickup passenger counts
- drop-off counts

When a pickup floor is serviced:

1. boarded passenger counts are added to the elevator
2. associated destinations are released into pending stops

When a destination floor is serviced:

1. drop-off passengers are removed
2. the elevator continues or becomes idle depending on remaining work

## 5. Auto Mode Flow

When the user runs an `auto ...` command:

1. `InputController` switches the system mode to `AUTO`
2. `AutoController.start(...)` begins request generation on its own thread
3. auto-generated requests are posted into the same `INPUT(id=0, type='F')` path used by manual requests
4. each generated request includes:
- source
- destination
- passenger count

This means manual and auto requests use the same scheduler and elevator runtime flow.

## 6. View Update Flow

`ElevatorController` does not write directly to the UI.
Instead, it publishes snapshots through `ElevatorOutputPublisher`.

`FrameView` consumes the latest `OUTPUT` messages and renders:

- floor
- passenger count
- direction/state label
- elevator state color

`ConsoleView` is input-oriented and does not render ongoing state the same way as the Swing view.

## 7. Shutdown Flow

### 7.1 Trigger

Shutdown is triggered when:

- the user enters `exit`
- or the window close handler calls back into `ApplicationCoordinator.shutdown()`

### 7.2 Shutdown sequence

`ApplicationCoordinator.shutdown()`:

1. guards against duplicate shutdown requests
2. stops `AutoController` if it is running
3. closes `FrameView` if it exists
4. interrupts tracked worker threads
5. waits for them to stop using `join(...)`
6. copies current elevators into `Building`
7. captures pending scheduler input requests
8. persists state through `BuildingStateService.saveBuilding(...)`
9. returns a boolean result instead of forcing JVM termination

This design keeps shutdown testable and avoids using `System.exit(...)` inside runtime coordination code.

## 8. Current Design Contracts

These contracts are important for correct behavior:

1. `InputController` must only enqueue validated manual request strings.
2. `Scheduler` assumes request strings in the queue are parseable.
3. `Scheduler` must set the elevator destination after posting the pickup assignment.
4. `ElevatorController` expects the paired destination to appear within its timeout window.
5. `FrameView` consumes output messages and renders the latest observed state.

## 9. Known Runtime Limitations

1. Passenger count is tracked and displayed, but scheduling is not yet capacity-aware.
2. Console mode still depends on blocking terminal input semantics.
3. The in-memory message bus is intentionally simple and not meant to model production-grade event infrastructure.

## 10. Practical Mental Model

Use this simplified model when reasoning about the system:

1. input enters `INPUT(id=0, 'F')`
2. scheduler converts it into a per-elevator assignment
3. elevator controller updates one elevator model
4. output publisher writes snapshots to `OUTPUT`
5. Swing view consumes those snapshots
6. shutdown persists the final building state
