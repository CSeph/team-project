# Movie design and preservation boundaries

Movie search and selected details reuse the existing application input/output ports. Saved-movie edits use one focused collection use case shared by details and profile controls. `MovieFeature` groups their installation into one composition operation, keeping movie wiring out of account/settings methods. `AppBuilder.addSearchMovieUseCase()` calls it; `Main` keeps the startup chain from `main`.

## Responsibilities and exchanged values

| Component or boundary | Input | Responsibility and output |
| --- | --- | --- |
| `MovieFeature` | Movie factory, existing views, card container, navigation | Installs search, selected metadata, and optional shared saved-movie controls; preserves existing account/settings wiring. |
| Search controller → `SearchMovieInputBoundary` | Title and filter choices → `SearchMovieInputData` | Existing search rules validate input and apply filter strategies. |
| Details controller → `MovieDetailsInputBoundary` | Selected provider ID | Details rules validate identity and return a typed movie or failure. |
| Movie use case → data-access interfaces | Title or ID | Interchangeable provider returns immutable `Movie`/`MovieWarning` values. |
| Use case → output interfaces | Typed output DTO or failure code/message | Presenter updates the matching view model. |
| View model → Swing view | Movie/result state and notifications | Search cards or metadata summary render the latest state. |
| `MovieMetadataPanel` → `MovieReportsPanel` | Immutable report values | The report child owns the table, compact columns, and full-description dialog. |
| `MovieJsonOutput` → `MovieJsonService` | Title or provider ID | The same use cases produce fresh native-field JSON for outer-layer callers. |
| `SavedMoviesInputBoundary` → `SavedMoviesInteractor` | Movie ID or loaded immutable `Movie` | Loads membership, saves, or removes through a persistence port; returns one collection DTO. |
| `SavedMoviesInteractor` → `SavedMoviesDataAccessInterface` | Current username and movie snapshot/ID | Updates the separate movie collection without another API request. |
| `SavedMoviesController` → presenter/view models | Worker outcome and current selection | Serializes edits, rejects stale sessions/selections, and updates details and profile state. |
| `SavedMoviesProfileDataAccessObject` | Existing overview port plus saved-movie port | Delegates existing fields and supplies the persistent collection to the unchanged overview use case. |
| `TriggerPreferencesDataAccessInterface` → `TriggerPreferencesAdapter` | Username and supported preferences | Adapts to `main`'s existing settings port and shared account DAO. |

The HTTP adapter implements application-owned ports, so runtime data can travel outward while source dependencies remain inward. Entities and use cases contain no Swing, HTTP, or `org.json` imports. Native provider data becomes immutable Java values; only the outer JSON service creates `JSONObject`/`JSONArray` output.

## SOLID decisions

| Principle | Decision |
| --- | --- |
| SRP | Mapping, transport, use-case coordination, presentation, and report interaction have separate owners. Extracting the report component reduces mixed responsibilities in the metadata view. Account verification belongs to separate test files. |
| OCP | Another movie provider can implement the same search/details ports. Embedding views supply navigation callbacks. Preference compatibility is added through an adapter; a profile decorator overrides saved-movie retrieval without editing the existing account provider. |
| LSP | Live and sample providers use the same typed boundaries and not-found behavior. Unsupported optional movie-review scores remain unavailable rather than being fabricated. Existing constructors and callbacks remain usable by teammates. |
| ISP | Search and selected-details operations retain narrow input/output/data-access ports. JSON clients need only `MovieJsonOutput`; the report component needs only report values; saved-movie clients need only their collection boundary. |
| DIP | Use cases depend on application-owned interfaces. Factories and the movie installation facade inject providers, presenters, executors, and navigation. |

Search and details retain their two interactors because title search/filtering and selected-item validation are separate application operations. One additional saved-collection interactor handles membership, save, and removal rather than introducing a controller/interactor pair per button. The JSON output reuses both and adds no JSON-specific interactor or controller. Consolidating them into one unrelated operation would obscure their responsibilities.

`MovieServiceException` marks explanations authored by the HTTP adapter that are safe to show,
such as authentication rejection or rate limiting. Other `MovieDataAccessException` failures keep
main's generic search-error message, preserving the existing contract and avoiding raw diagnostics.

## Patterns

- **Decorator:** `MovieMetadataController` implements the details input boundary and adds asynchronous execution plus superseded-result suppression while delegating the actual operation. `SearchMovieController.AsyncSearch` similarly decorates the search input boundary. `SavedMoviesController` decorates collection input with serialized background work and session/selection checks. `SavedMoviesProfileDataAccessObject` decorates the existing overview port, changing only saved-movie retrieval. This is an implemented pattern beyond Factory, Builder, Strategy, Observer, Adapter, and Facade.
- **Template Method:** `PosterImages` supplies `SwingWorker`'s background-fetch and UI-completion hooks; Swing controls the lifecycle. Network work stays outside the event-dispatch thread.
- **Composite:** `MovieMetadataPanel` embeds the independent `MovieReportsPanel`; Swing labels, tables, scroll panes, and buttons form reusable parent/child components.
- **Adapter:** the HTTP DAO maps the provider to inward-facing movie ports; `TriggerPreferencesAdapter` maps the compatibility preference port to the existing account-settings port.
- **Observer:** existing view-model listeners drive search, selected-movie, and saved-membership rendering.
- **Strategy:** existing genre, year, and minimum-rating filters remain interchangeable predicates.
- **Factory / Facade:** `MovieApiFactory` supplies use cases around a chosen provider; `MovieFeature` exposes one movie installation operation and `MovieJsonOutput` exposes two outer-layer JSON operations.

The source Javadocs identify the relevant principle and actual pattern or role in the larger structure; they do not imply that every helper independently implements an entire pattern.

## Integrity of teammates' implementations

The merge retains `main`'s account, login, signup, logout, settings, profile, and analysis implementation files rather than applying `twang`'s older account DAO or project-wide reformatting. Changes to existing production code are confined to movie/search integration, the movie composition entry point in `AppBuilder`, and the requested removal callback/card wiring in the profile view. The profile's logout, preference, review, and navigation actions retain their existing implementation. Shared build/style configuration is maintained separately.

`main`'s profile overview continues to use its configured provider for preferences and reviews. A decorator supplies its real per-user saved collection. The existing overview controller refreshes when the profile becomes visible, including after account editing. Settings persistence still supports only the existing implementation's available categories; native provider topic IDs do not replace that contract.

The saved-movie DAO owns a separate atomic, quoted UTF-8 CSV table; account/settings files keep their original writer and schema. It copies card metadata from the already-loaded immutable movie, while opening details always uses the provider ID for a fresh API request. Ownership is keyed by the existing username. The DAO follows the existing retained `User` object through an in-process rename and commits its owner-row update on access.

## Documentation and style policy

Owned classes, interfaces, constructors, and methods document:

- where input comes from;
- the action performed;
- where output is returned, displayed, or delegated;
- the most relevant SOLID principle, explained in one sentence;
- the implemented design pattern or the method's role within that pattern.

These descriptions use Javadoc bullet lists and normal parameter/return/exception tags. GUI code uses Swing (`javax.swing`), with AWT only for its layouts, events, images, and graphics.

Checkstyle scans all production and test Java. Exact file/check/line/column baseline entries preserve existing violations in protected `main` files; new violations are not broadly excluded. `AppBuilder` and the narrowly extended `ProfileOverviewView` keep `main`'s four-space style through indentation-specific exceptions. Their other rules still apply; relocated legacy entries cover only preserved source locations. Spotless applies only to movie-owned files, avoiding edits to teammates' source. See [TESTING.md](TESTING.md) and `code/checkstyle/README.md` for build details.

The old rendered/class/sequence diagrams predate this integration. Their [guide](uml/README.md) explicitly marks them historical; no replacement images are generated by this merge.
