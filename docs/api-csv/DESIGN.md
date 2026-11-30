# Design and SOLID reasoning

The implementation extends teammates' working search and account contracts. It adds a selected-movie use case rather than assigning movie details to `mainpage_overview`, which is now the account-profile overview. The two public outputs share the same application use cases and data-access ports.

## Dependency direction and exchanged values

| Boundary | Caller and contract | Exchanged value |
| --- | --- | --- |
| Swing to application | Search controller through `SearchMovieInputBoundary`; metadata panel through injected `MovieDetailsInputBoundary` | Search input DTO or provider ID string |
| Application to provider | `SearchMovieDataAccessInterface` / `MovieDetailsDataAccessInterface` | Query/ID into the adapter; typed `Movie` entities back |
| Application to presenter | `SearchMovieOutputBoundary` / `MovieDetailsOutputBoundary` | Output DTO or stable failure code plus message |
| Presenter to panel | `MovieMetadataViewModel` and `Runnable` notifications | Immutable movie snapshot, loading state, and error text |
| Teammate outer-layer consumer to JSON facade | `MovieJsonOutput` | Query/ID in; fresh `JSONObject` out |
| Account use cases to CSV adapter | Existing signup/login/change-password/logout ports | `User`, username, and session state |
| Settings use case to preference adapter | `TriggerPreferencesDataAccessInterface` | `List<TriggerPreference>` and category identity |
| HTTP adapter to provider | Java `HttpClient` | HTTPS request and JSON response text |
| CSV adapter to filesystem | Package-private `CsvFile` | UTF-8 rows with atomic file replacement |

The runtime call may travel outward through a provider port, while the source dependency points inward: `DoesTheDogDieMovieDataAccessObject` implements interfaces owned by the application layer. The application does not instantiate or import this concrete HTTP adapter. Native JSON values become defensive Java maps/lists before entering the entities. The JSON facade reconstructs `JSONObject` only in the adapter layer.

## SOLID principles

| Principle | Concrete decision and benefit |
| --- | --- |
| Single responsibility | `MovieJsonMapper` translates provider fields; the HTTP DAO owns transport and provider failures; interactors coordinate application rules; presenters translate output to view state; `MovieMetadataPanel` renders it. `CsvFile` owns quoting/atomic files, while `FileUserDataAccessObject` maps account and preference records. |
| Open closed | A provider can implement the two movie DAO ports without rewriting search, metadata display, or JSON consumers. Existing `MovieFilter` strategies remain the extension point for filtering. New outputs implement application output boundaries rather than changing the retrieval logic. |
| Liskov substitution | Live and in-memory providers satisfy the same search/details contracts. Both return movie identities and typed values, while an absent movie is signaled consistently. HTTP-specific failures are translated to the existing application data-access exception. Compatibility constructors/getters for `Movie`, `MovieResult`, the search controller, and the account DAO remain usable by teammates. |
| Interface segregation | Search, selected-movie details, account credentials, and preferences have separate ports. The panel only needs a details input port; JSON callers only need `MovieJsonOutput`. A settings caller does not need CSV paths or HTTP methods. The private JSON capture implements the two narrow output boundaries because it intentionally supports both operations. |
| Dependency inversion | Interactors depend on application-owned input/output/data-access interfaces. Outer adapters implement those ports. `MovieApiFactory` and `AppBuilder` inject concrete providers, presenters, and executors at composition time. No business-rule class depends on Swing, `org.json`, or `HttpClient`. |

These are implementation decisions for this portion of the project, not a claim that every inherited class or unfinished teammate feature fully satisfies SOLID. Existing empty/TODO account and profile actions are recorded separately.

## Design patterns used

**Adapter:** the HTTP DAO implements movie retrieval ports; the JSON service adapts application responses to a public JSON contract; presenters adapt DTOs to view state. The CSV DAO adapts existing account and preference ports to file storage.

**Observer:** the existing search model/listener pattern is retained. The metadata view model sends notifications to its panel without depending on Swing.

**Decorator:** `MovieMetadataController` implements the details input boundary while adding worker/UI dispatch and latest-selection handling around an injected use case. The search controller's private asynchronous input adapter adds the same behavior to the existing search input port. The HTTP response subscriber wraps/delegates to a body subscriber while enforcing the response-size limit.

**Factory and composition root:** `MovieApiFactory` builds the same use cases around injected provider ports. Its `fromConfiguration()` composition method uses `resolveKey` to resolve environment, JVM property, per-user properties file, then the bundled `/movie-api.properties` classpath resource for the live API. The tracked shared credential is a composition resource, included in the packaged JAR; optional runtime overrides keep the same precedence. `configuredKey` remains the runtime-only helper used by its unit tests, and `fromEnvironment()` remains environment-only. `AppBuilder` uses that live provider; the standalone demo uses samples only with an explicit `--offline` flag. Configuration choices remain outside the business-rule layer, and existing `UserFactory` remains the account creation point.

**Strategy:** the existing `MovieFilter` implementations remain independent filtering strategies. Live API results deliberately have no invented aggregate review score. The UI disables its minimum-rating control in live mode; direct use of that filter still excludes unavailable ratings.

The JSON service also acts as a small facade for teammates, reducing the number of classes an outer-layer caller needs to know. It does not bypass the use cases or return raw HTTP transport objects to the application layer.

## Presentation labels and native data stay separate

OUTPUT 2 formats movie details with readable labels and omits internal/provider identifiers from the displayed metadata. Its report table uses compact header-aware timing/severity columns and renders missing timing/severity as `-`. These changes occur in `MovieMetadataPanel`; `Movie`, `MovieWarning`, the input/output ports, and OUTPUT 1 native JSON retain their data and schema.

A left-button double-click in the Description column opens the full report in a read-only, word-wrapped modal view with vertical scrolling only. View/model row and column conversion preserves the selected report when a table is sorted or reordered. The panel's public constructor is unchanged. A package-private callback constructor and content factory allow headless tests to verify this interaction without opening a dialog.

Teammates can retrieve the complete native payload through `MovieJsonOutput.search(query)` and `details(id)`, and inspect it in the existing native JSON tab of `MovieApiDemo`. These consumers use the JSON interface rather than reading panel text or introducing UI dependencies into the backend. The friendly display and complete native payload remain separate outputs.

## How existing files are reused

`SearchMovieView` already renders result cards and exposes movie-selection callbacks. `SearchMovieController`, `SearchMovieInteractor`, existing search DTOs, `SearchMoviePresenter`, and the search view model remain the search chain. The implementation adds native-field snapshots to the existing movie/result types while retaining their old constructors. It supplies an API DAO behind the same search port and connects result selection to the new details input boundary. `MovieCardPanel` retains its selection button and renders asynchronously fetched posters with a fallback.

`AppBuilder` preserves account views and profile navigation and adds the metadata card through `addMovieMetadataUseCase()`. It uses the configured live provider and reports missing/invalid configuration or service failures instead of substituting sample data. A package-private injection constructor and `buildContent()` let tests exercise the actual application composition without creating a frame. The search/profile movie-selection hooks are connected without implementing other teammates' upload, review, account-settings, or subtitle-analysis screens. The profile overview's existing saved movie examples may use sample identities that the live provider rejects. Explicit sample data remains available to tests and the `--offline` demo through the same provider interfaces.

`FileUserDataAccessObject` continues to implement the same four account persistence interfaces and adds the preference port. The existing `User`, `TriggerProfile`, `TriggerPreference`, category identity, and enum types are reused. Minimal restoration constructors and a selection getter allow faithful disk reload without resetting profile history. Existing use cases continue to control signup, authentication, and password changes.

## Diagrams

1. [Movie feature class design](uml/1a-Movie-Class-Design.svg) and [CSV persistence class design](uml/1b-CSV-Class-Design.svg) show classes, interfaces, important methods, realization arrows, associations, and meaningful multiplicities.
2. [Calls to OUTPUT 2](uml/2a-Panel-Cross-Layer-Calls.svg) and [calls to OUTPUT 1](uml/2b-JSON-Cross-Layer-Calls.svg) show runtime messages, interface methods, DTOs, IDs, native maps, JSON, and UI/worker dispatch.
3. [Whole project architecture](uml/3-Whole-Project-Architecture.svg) shows all current subsystems at package level with representative classes. `[T]` and gold node fills identify Toby's added/integrated part. Layer backgrounds remain separately color coded.

[Movie-API-Architecture.pdf](uml/Movie-API-Architecture.pdf) collects the diagrams as vector pages. The `.puml` files alongside each SVG are editable sources. The diagram labels about choosing live/sample providers describe the composition capability; normal `Main` now uses configured live data and samples are explicit demo/test choices. The whole-project view is intentionally a subsystem diagram: it includes account/profile/subtitle analysis and their dependencies without implying that their placeholders have been completed.
