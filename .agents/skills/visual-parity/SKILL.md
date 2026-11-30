---
name: visual-parity
description: OneDrive 1:1 visual parity workflow distilled from pstack's visual-parity playbook. Use when designing, building, or reviewing any DaySpace screen or UI component.
---

# Visual Parity Playbook (OneDrive 1:1)

1. **Baseline Spec First**: Before coding any screen, map every element to its Microsoft OneDrive Android counterpart (header, search pill, bottom nav, folder/file row, 3-dot sheet, FAB `+` sheet, spacing, Fluent 2 colors, typography).
2. **Shared Primitives First**: Build and verify shared OneDrive components (`OneDriveTopSearchBar`, `OneDriveBottomNav`, `OneDriveFolderRow`, `OneDriveFileRow`, `OneDriveOverflowSheet`, `OneDriveCreateFabSheet`) before composing feature screens.
3. **Real Screenshot Gate**: After implementing each screen or phase:
   - Run the app on the Android emulator/device.
   - Capture screenshots (`adb exec-out screencap -p`).
   - Inspect the rendered screenshot visually against the OneDrive Android reference.
   - Fix any alignment, padding, typography, icon, or color discrepancies immediately.
4. **Zero Unrequested Drift**: Never add SaaS dashboards, custom widgets, or decorative buttons that break OneDrive's layout language.
