---
name: architecture
description: Foundational thinking, domain modeling, and boundary discipline playbook distilled from pstack. Use when designing Room schemas, repositories, ViewModels, or navigation contracts.
---

# Architecture Playbook

1. **Foundational Thinking**: Define core Kotlin domain models, Room entities/relations, and sealed UI states before writing feature screens.
2. **Model the Domain**: Replace scattered `if/when` flags with explicit enums, sealed classes, and state machines (e.g., `TaskStatus`, `GoalScope`, `JournalEntryState`).
3. **Boundary Discipline**: Validate and normalize external inputs (Photo Picker URIs, notification intents, user text) at the data/UI boundary; keep domain & repository logic clean and predictable.
4. **Type System Discipline**: Make illegal states unrepresentable. Use non-null types, `@Immutable` UI state models, and typed navigation routes.
5. **Minimize Reader Load**: Keep ViewModels and Composables focused; extract shared OneDrive primitives instead of duplicating list/card code.
