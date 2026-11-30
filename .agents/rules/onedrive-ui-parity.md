# OneDrive 1:1 UI Parity Rules

- **Reference Target**: Microsoft OneDrive Android (Fluent 2 design language).
- **5-Tab Bottom Navigation**:
  1. `Trang chủ` (Home)
  2. `Không gian` (My Files)
  3. `Kế hoạch` (Shared / Plans)
  4. `Bộ sưu tập` (Photos — 2-column Pinterest Masonry inside OneDrive Photos shell)
  5. `Tôi` (Me — Profile, Personal Data Overview bar, Settings)
- **Visual Parity Gate**:
  - Before coding any screen, consult the OneDrive ↔ DaySpace UI mapping table.
  - After building each screen, capture a real screenshot from the running Android app (`adb exec-out screencap -p` or Compose Preview render) and compare layout, spacing, header, search pill, typography, colors, icons, list/folder rows, and bottom sheets against OneDrive Android.
  - Fix any visual drift immediately. Do not add unrequested SaaS cards or dashboards.
- **Branding**: Use DaySpace branding and Vietnamese default strings (with English support). Never use Microsoft or OneDrive trademarks/logos.
