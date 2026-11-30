# Architecture & Data Rules

- **Clean Layered MVVM**:
  - `ui/theme/` (OneDrive/Fluent 2 tokens: colors, typography, shapes)
  - `ui/components/` (Shared OneDrive primitives: TopSearchBar, BottomNav, FolderRow, FileRow, OverflowSheet, CreateFabSheet)
  - `presentation/` (Screens + ViewModels + immutable UiState)
  - `navigation/` (Navigation Compose + Deep Links)
  - `domain/` (Domain models & UseCases)
  - `data/` (`database/`, `repository/`, `storage/`, `notification/`)
- **Boundary Discipline**: Validate external inputs (Photo Picker URIs, user forms, notification extras, intent deep links) at boundaries; keep domain logic pure.
- **Type System Discipline**: Use Kotlin sealed interfaces/classes for screen states (`Loading`, `Empty`, `Content`, `Error`) and enums/value types for Task Priority, Status, Goal Scope.
- **Local-First Persistence**: All user data lives in Room (11 tables) + DataStore Preferences + internal app storage (`filesDir` for images). Never rely on temporary `content://` URIs without copying or persisting access.
- **Privacy & Security**: Never hardcode secrets. Never send personal data externally without explicit user configuration and consent.
