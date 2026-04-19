# Request Handling Logic Flow

This document focuses on the lifecycle of a single elevator request in the current application.
It is intentionally narrower than `logic-flow.md`, which covers the wider system runtime.

```mermaid
flowchart TD
    A[Console input or auto-generated request] --> B[InputController]
    B --> C{Manual request?}
    C -->|Yes| D[InputValidator.validate]
    D -->|Invalid| D1[Log warning and reject]
    D -->|Valid| E[post INPUT id=0 type='F']
    C -->|No, auto mode| E

    E --> F[Scheduler loop]
    F --> G[Peek next request from INPUT]
    G --> H[Parse source, destination, passenger count]
    H --> I[Select elevator through SchedulingStrategy]
    I --> J{Elevator selected?}
    J -->|No| J1[Keep request in queue for retry]
    J -->|Yes| K[Consume request]
    K --> L[reserveAssignment on elevator]
    L --> M[post INPUT id=elevatorId type='M' message='source:passengerCount']
    M --> N[elevator.setNextTarget destination]

    N --> O[ElevatorController.processSchedulerMessages]
    O --> P[Consume 'M' message]
    P --> Q[Parse pickup floor and passenger count]
    Q --> R[Wait for assigned destination]
    R --> S{Destination available?}
    S -->|No| S1[publishInfo missing destination]
    S -->|Yes| T[model.addExternalRequest source, destination, passengerCount]
    T --> U[publish queued confirmation]

    U --> V{Elevator has pending work?}
    V -->|No| V1[markIdle and publish snapshot]
    V -->|Yes| W{Should stop at current floor?}
    W -->|Yes| X[Stop, open doors, consume stop, publish snapshot]
    W -->|No| Y[stepOneFloor]
    Y --> Z[publishSnapshot]
    Z --> W
    X --> W

    Z --> AA[FrameView consumes OUTPUT messages]
    X --> AA
```

## Summary

The important thing to remember is that requests move through five stages:

1. validation and enqueue
2. scheduler assignment
3. elevator pickup processing
4. movement and stop handling
5. output publication to the view

Manual requests and auto-generated requests share the same downstream flow once they enter the scheduler queue.
