# Architecture

This project follows **Clean Architecture** with an **MVP / ViewModel-driven Swing UI**. Business rules live in the inner layers (`entity` and `use_case`) and know nothing about Swing, CSV files, JSON, or HTTP.

---

## Dependency Rule

Dependencies point strictly **inward**:

```
app  ──▶  view / data_access / detection
              │
              ▼
      interface_adapter
              │
              ▼
          use_case  ──▶  entity
```

- **`entity`** depends only on standard Java types (and within `entity`).
- **`use_case`** depends only on `entity` and standard Java types; it talks to persistence, external APIs, and presenters solely through interfaces (`*DataAccessInterface`, `*OutputBoundary`).
- **`interface_adapter`** adapts between UI/API callers and use-case boundaries without importing Swing, HTTP, JSON, or concrete DAOs (for the movie adapters, this boundary is enforced automatically by `src/test/java/architecture/ApiCsvArchitectureTest.java`).
- **`app`** is the composition root that instantiates concrete DAOs, interactors, presenters, controllers, and views and wires them together.

---

## Package Layout

### Application Source (`src/main/java/`)

| Package | Layer | Purpose |
|---|---|---|
| `entity` (`entity.account`, `entity.movie`) | Entities | Core domain objects and enums (`User`, `Movie`, `MovieWarning`, `TriggerProfile`, `TriggerPreference`, `TriggerCategory`, `SeverityThreshold`, `WarningResponse`, `CaptionSegment`, `TriggerDetection`). |
| `use_case` | Use Cases | Application business rules organized by feature (`account/*`, `search_movie`, `movie_details`, `saved_movies`, `mainpage_overview`, `analyze`). Each feature typically defines an `InputBoundary`, `InputData`, `Interactor`, `OutputBoundary`, `OutputData`, and data-access interface(s). |
| `interface_adapter` | Interface Adapters | Controllers, presenters, view models, UI state objects, navigation (`ViewManagerModel`, `ViewSwitcher`), and JSON output adapters (`MovieJsonService`). |
| `view` | Frameworks & Drivers (UI) | Swing views and reusable UI components (`LoginView`, `SignupView`, `LoggedInView`, `SearchMovieView`, `MovieMetadataPanel`, `MovieReportsPanel`, `MovieCardPanel`, `ProfileOverviewView`, `EditTriggerProfileView`, `UiTheme`) plus `ViewManager`, which switches `CardLayout` cards when `ViewManagerModel` changes. |
| `data_access` | Frameworks & Drivers (I/O) | Concrete persistence and API adapters: local CSV storage (`FileUserDataAccessObject`, `TriggerPreferencesAdapter`), Supabase Auth/profile/movie/saved-movie/community DAOs (`data_access.supabase`, `data_access.trigger_warning`, `SupabaseSavedMoviesDataAccessObject`, `SupabaseMovieDataAccessObject`), DoesTheDogDie HTTP client & mapper (`DoesTheDogDieMovieDataAccessObject`, `MovieJsonMapper`), sample/in-memory stores, profile decorators (`LoggedInUserProfileDataAccessObject`, `SavedMoviesProfileDataAccessObject`), and `.srt` parsing (`SrtCaptionSource`). |
| `detection` | Frameworks & Drivers (Analysis) | Keyword-based subtitle trigger detection (`KeywordTriggerDetector`, `DefaultLexicon`) implementing `use_case.analyze.TriggerDetector`. |
| `app` | Composition Root | Entry points and wiring: `Main`, `AppBuilder`, `MovieFeature`, `MovieApiFactory`, and the CLI subtitle demo `AnalyzeSubtitlesDemo`. |

### Supporting Directories

| Path | Purpose |
|---|---|
| `src/test/java/` | Unit, integration, Swing panel, architecture (`ApiCsvArchitectureTest`), and packaged-JAR (`PackagedMovieApplicationIntegrationTest`) tests. |
| `src/main/resources/` | Sample subtitle file (`sample.srt`) and the template API config (`movie-api.properties.example`). |
| `Project Visuals/` | PlantUML class, flow, and sequence diagrams (`uml-trigger-class-diagram.puml`, `uml-sequence-diagram-account.puml`, `movie-use-cases/*.puml`). |
| `code/checkstyle/` | Checkstyle rules, suppressions baseline, and Spotless setup docs (`code/checkstyle/README.md`). |

---

## How to Read the Codebase

1. **Start at the entry point:** Open `src/main/java/app/Main.java`. It constructs `AppBuilder`, registers views and use cases step by step, and opens the Swing `JFrame` starting on the login view.
2. **Trace the wiring:**
   - Account, profile overview, and trigger-settings flows are wired directly in `AppBuilder.java`.
   - Movie search, metadata details, and saved-movie actions are isolated behind `MovieFeature.java` and `MovieApiFactory.java`.
3. **Follow a single feature end-to-end:** Pick one feature folder (for example `search_movie` or `account/login`) and trace the request cycle:
   1. A Swing panel in `view/` captures user input and calls a `Controller` in `interface_adapter/`.
   2. The `Controller` packages an `InputData` object and invokes the `InputBoundary` implemented by an `Interactor` in `use_case/`.
   3. The `Interactor` reads/writes via a `*DataAccessInterface` (implemented in `data_access/` or `detection/`), applies business rules on `entity/` objects, and passes `OutputData` to an `OutputBoundary`.
   4. The `Presenter` in `interface_adapter/` updates the `ViewModel`'s `State` (and `ViewManagerModel` if switching screens) and notifies listeners so the Swing `view/` re-renders.
