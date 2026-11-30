---
name: investigation
description: Root-cause bug investigation and runtime forensics playbook distilled from pstack. Use before fixing any crash, UI glitch, notification failure, or persistence bug.
---

# Investigation & Bug Fix Playbook

1. **Reproduce first**: Trigger the bug on the real surface (unit test, Room test, or Android emulator) before writing any fix.
2. **Binary-search the cause**: Form explicit hypotheses, add targeted logging/assertions or inspect state, and eliminate hypotheses until one mechanism survives with runtime evidence.
3. **Fix root causes**: Trace the symptom back to the first place the system went wrong. Do not add silent null-checks or band-aid guards for invalid states that shouldn't exist.
4. **Verify on the same surface**: Re-run the exact reproduction case and confirm it passes. Add a regression test for the root cause.
5. **Attack the premise**: If two fixes fail the same check, stop, write down the shared assumption, and test that assumption directly.
