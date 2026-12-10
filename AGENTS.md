# Continental DM — Project Agent Rules (Antigravity + pstack-derived)

## 1. Mission
Build **Continental DM — Personal Life Manager** as a real, production-grade Android native app (Kotlin, Jetpack Compose, Material 3, Room, WorkManager/AlarmManager) that achieves **1:1 visual & UX replication of Microsoft OneDrive on Android**, replacing cloud storage features with personal life management.

## 2. Non-Negotiable Principles
1. **OneDrive 1:1 Visual Fidelity First**: Never invent a new Design System, SaaS dashboard, or generic Material layout. Every screen, header, search pill, bottom nav, folder/file row, 3-dot sheet, and FAB sheet must match OneDrive Android's structure. Only `Photos` uses a 2-column Pinterest-style Masonry grid inside OneDrive's Photos shell.
2. **Prove It Works**: Never declare a task or phase done because "it compiles". Verify against the running Android app (emulator/device + tests + screenshot comparison).
3. **Foundational Thinking & Model the Domain**: Design Room entities, Kotlin sealed states, and clean module boundaries before writing UI or business logic. Make illegal states unrepresentable.
4. **Fix Root Causes**: When debugging, reproduce first, trace to the root cause with runtime evidence, then fix. Never guess or apply band-aid guards for invalid states.
5. **Test Behavior, Not Implementation**: Write tests that verify user-observable behavior and Room persistence across restarts, not internal private wiring.
6. **Laziness Protocol & Subtract Before You Add**: Write the smallest, cleanest change that solves the problem. No dead code, no decorative/fake buttons, no mock data in shipped screens.

## 3. Workspace Customizations
- Rules: `.agents/rules/` (`engineering.md`, `architecture.md`, `verification.md`, `onedrive-ui-parity.md`)
- Skills: `.agents/skills/` (`poteto-mode`, `investigation`, `architecture`, `tdd-verification`, `visual-parity`, `interrogate-review`)
