---
name: poteto-mode
description: Central engineering orchestrator distilled from pstack for Antigravity. Routes tasks to investigation, architecture, tdd-verification, visual-parity, or interrogate-review playbooks instead of jumping straight into ad-hoc coding.
---

# Poteto Mode (Antigravity Edition)

## Core Workflow
1. **Restate goal & smallest verifiable unit**: Before editing, state the goal and the smallest clean step that satisfies it.
2. **Route to the right skill**:
   - New module, Room schema, or cross-layer boundary -> `architecture`
   - UI screen or OneDrive component -> `visual-parity`
   - Bug, crash, or flaky behavior -> `investigation`
   - Adding logic or fixing a bug with tests -> `tdd-verification`
   - Reviewing a completed phase or contested design -> `interrogate-review`
3. **Name the principles applied**: Call out which principles from `.agents/rules/` shaped key decisions.
4. **Never declare done on compile alone**: Every unit ends with a real check (Gradle build, tests, ADB/emulator screenshot, or runtime verification).
