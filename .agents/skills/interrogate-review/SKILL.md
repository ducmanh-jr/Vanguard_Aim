---
name: interrogate-review
description: Adversarial code and design review playbook distilled from pstack. Use at phase boundaries to catch edge cases, dead code, UI drift, and missing error handling.
---

# Interrogate & Review Playbook

1. **Challenge Every Assumption**: Inspect the diff and running app for hidden edge cases (empty states, long Vietnamese text wrapping, process death, missing permissions, orientation/screen size changes).
2. **Subtract Before You Add**: Flag and remove unused imports, dead branches, placeholder buttons, or duplicated UI code.
3. **Verify Contract Completeness**: Confirm every visible action (3-dot menu, sort/filter, search, FAB `+`, Back navigation) executes real logic and persists to Room/DataStore.
4. **Check Parity & Cleanliness**: Ensure no Microsoft/OneDrive trademarks were copied while preserving 1:1 layout fidelity.
