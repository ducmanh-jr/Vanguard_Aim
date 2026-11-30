# Verification & Quality Gate Rules

- **Sequence Work into Verifiable Units**: Every phase must compile (`./gradlew assembleDebug`), pass tests (`./gradlew test`), and pass visual inspection before moving to the next phase.
- **Prove It Works**:
  - Verify CRUD persistence across app restarts.
  - Verify `POST_NOTIFICATIONS`, `BOOT_COMPLETED` rescheduling, and notification deep links on a real Android runtime/emulator.
  - Verify Gallery image persistence after app close/reopen.
- **Test Behavior, Not Implementation**: Assert Room DAO queries, ViewModel state transitions, and UI interactions rather than internal implementation details.
- **No Fake UI**: Every visible button, menu item, 3-dot action, search bar, and filter chip must execute real functionality.
