# UML Diagrams (Project-Accurate)

This folder contains UML diagrams generated from the current codebase implementation.

## Files

- `class-diagram.puml`
  - Full class-level architecture (models, controllers, view, messaging, persistence, and related packages)
  - Includes key attributes, operations, and relationships

- `sequence-request-flow.puml`
  - Runtime flow for a standard request such as `1:4`
  - Shows how InputController, Scheduler, ElevatorController, Elevator, Messages, and FrameView interact

- `sequence-shutdown-serialize.puml`
  - Runtime flow for `exit` command
  - Shows thread interruption and state serialization to `building_state.json`

## How to render

Use any PlantUML renderer:

- VS Code PlantUML extension
- IntelliJ PlantUML plugin
- PlantUML CLI

Example CLI:

```bash
plantuml class-diagram.puml sequence-request-flow.puml sequence-shutdown-serialize.puml
```
