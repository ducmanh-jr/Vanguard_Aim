---
name: tdd-verification
description: Behavior-driven testing and Prove-It-Works verification playbook distilled from pstack. Use when writing unit/Room/UI tests or validating a completed phase.
---

# TDD & Verification Playbook

1. **Test Behavior, Not Implementation**: Assert what callers and users observe (Room persistence across reopen, ViewModel state transitions, filter/search results, notification scheduling), not private helper calls.
2. **Sequence Verifiable Units**: Break each phase into small units that each end in `./gradlew test` or `./gradlew assembleDebug` + runtime verification.
3. **Prove It Works**:
   - Database: Verify Room schema, foreign keys, and CRUD survival across app restart.
   - Notifications: Verify `POST_NOTIFICATIONS` handling, `WorkManager`/`AlarmManager` scheduling, `BOOT_COMPLETED` receiver, and deep link navigation.
   - Media: Verify Photo Picker / Camera images are copied to internal storage and still render after process death.
4. **Honest Reporting**: Only claim checks that were actually run after the final edit, with exact command output.
