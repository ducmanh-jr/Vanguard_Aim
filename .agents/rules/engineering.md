# Engineering Rules (Distilled from pstack)

- **Laziness Protocol**: Avoid speculative abstractions, one-caller wrappers, or unnecessary layers. Prefer deletion and simplicity.
- **Foundational Thinking**: Define core data shapes, Room schemas, and state models before writing feature logic.
- **Redesign from First Principles**: When a new requirement conflicts with an existing design, redesign cleanly rather than patching around it.
- **Attack the Premise**: If two fixes assuming the same premise fail the same check, stop and test the premise directly.
- **Minimize Reader Load**: Keep functions small, shallowly nested, and single-purpose. Shrink mutable state scope.
- **Make Operations Idempotent**: Notification scheduling, DB migrations, and file imports must be safe to re-run without duplicating records or crashing.
- **Guard the Context Window**: Delegate broad exploration or independent multi-file tasks to subagents; keep summaries concise.
