# File contributions in the merged movie feature

Paths below are relative to the repository root. `main`'s account/settings/logout/profile/analysis implementations remain authoritative; this inventory does not claim that those implementations were rewritten.

## Composition

| File | Contribution |
| --- | --- |
| `src/main/java/app/MovieFeature.java` | Facade installing live search, selected details, and optional saved-movie controls through callbacks and input boundaries; its original installation signature remains available. |
| `src/main/java/app/AppBuilder.java` | Existing movie-search composition calls the facade and shares one saved-movie store with the overview decorator; teammate account/settings/logout implementations are retained. A headless content seam supports integration tests. |
| `src/main/java/app/MovieApiFactory.java` | Provider injection, credential resolution, search/details construction, and OUTPUT 1 composition. |
| `src/main/resources/movie-api.properties` | Existing bundled shared credential, retained at the owner's request; runtime overrides take precedence. |

`src/main/java/app/Main.java` retains `main`'s startup chain. Metadata installation happens when its existing search-use-case setup runs.

## API and application boundaries

| File or package | Contribution |
| --- | --- |
| `data_access/movie/DoesTheDogDieMovieDataAccessObject.java` | Search/details HTTP provider implementing application ports, bounded transport, and report-failure handling. |
| `data_access/movie/MovieJsonMapper.java` | Converts native provider fields and community reports into typed immutable values. |
| `entity/movie/Movie.java`, `MovieWarning.java` | Movie metadata/native values and available report timing/severity; existing movie constructor/getters remain available. |
| `use_case/search_movie/` | Existing title-search ports, DTOs, interactor, and filter strategies with provider/error handling and native metadata output. |
| `use_case/search_movie/MovieServiceException.java` | Identifies controlled, public-safe provider errors while retaining main's generic message for arbitrary data-access failures. |
| `use_case/movie_details/` | Narrow input/output/data-access ports, typed output, and selected-ID validation interactor. |
| `interface_adapter/search_movie/` | Existing search presentation/controller path with asynchronous input-port decoration. |
| `interface_adapter/movie_details/` | Details input decorator, presenter, and observable metadata state. |
| `interface_adapter/movie_api/MovieJsonOutput.java`, `MovieJsonService.java` | **OUTPUT 1:** native-field JSON access using the same movie use cases. |
| `use_case/saved_movies/` | One collection interactor, input/output/data-access boundaries, and immutable output DTO for status, save, and removal. |
| `interface_adapter/saved_movies/` | Shared asynchronous controller, presenter, and observable membership state for details and profile. |
| `data_access/account/FileSavedMoviesDataAccessObject.java` | Per-user movie snapshots, duplicate prevention, atomic CSV persistence, reload, and in-process account-rename tracking. |
| `data_access/account/CsvFile.java` | Quoted UTF-8 CSV parsing and atomic replacement used only by saved-movie storage. |
| `data_access/profile/SavedMoviesProfileDataAccessObject.java` | Overview-port decorator replacing only saved-movie retrieval while delegating existing session/preferences/reviews. |

Package paths in this table are under `src/main/java`.

## Swing components

| File under `src/main/java/view` | Contribution |
| --- | --- |
| `MovieMetadataPanel.java` | **OUTPUT 2:** embeddable selected-movie summary, loading/errors, poster, Details labels, parent-owned navigation, and optional bottom-right save/remove action. |
| `MovieReportsPanel.java` | Extracted report table, fitted short columns, missing-value dashes, and full wrapped description viewer. |
| `PosterImages.java` | Bounded asynchronous poster loading using SwingWorker lifecycle hooks. |
| `SearchMovieView.java`, `MovieCardPanel.java` | Existing search/filter/result behavior plus API posters and selected-details callbacks; saved cards can opt into a Remove button beneath View details. |

`ProfileOverviewView.java` adds only an optional saved-movie removal callback, its setter, and card wiring; existing account/profile actions and four-space formatting are retained. `MovieApiAttribution.java` remains removed.

## Shared account compatibility

`src/main/java/data_access/account/TriggerPreferencesAdapter.java` implements `use_case/account/TriggerPreferencesDataAccessInterface.java` by delegating to `main`'s `TriggerProfileDataAccessInterface`. It validates categories against the existing provider, copies request/output values, and preserves the shared account store.

The account/settings writer remains the existing `main` DAO, with its own schemas and limitations. The restored `CsvFile` helper serves the separate saved-movie table only; it does not replace or change that shared account writer.

## Separate tests

- `src/test/java/movie_api/unit/`: details, native JSON, and mapping rules.
- `src/test/java/movie_api/integration/MovieHttpIntegrationTest.java`: real Java HTTP against local fixture responses.
- `src/test/java/movie_api/end_to_end/MovieApiLiveEndToEndTest.java`: opt-in official API plus shared account/preferences disk round trip.
- `src/test/java/interface_adapter/search_movie/SearchMovieAdaptersTest.java` and `interface_adapter/movie_details/MovieMetadataControllerTest.java`: adapter dispatch and latest-request behavior.
- `src/test/java/view/MovieMetadataPanelIntegrationTest.java` and `MovieReportDescriptionTest.java`: summary/report rendering, navigation, click handling, wrapping, and column sizing.
- `src/test/java/app/AppBuilderApiIntegrationTest.java`: normal application composition, login/search/details, and local/live API cases.
- `src/test/java/app/MovieApiConfigurationTest.java`: environment/JVM/file/resource credential resolution.
- `src/test/java/app/MovieFeatureIntegrationTest.java`: panel navigation installed through the production movie facade with injected providers.
- `src/test/java/data_access/account/FileUserDataAccessObjectTest.java`, `AccountCsvEndToEndTest.java`, and `data_access/profile/ProfileCsvIntegrationTest.java`: shared account/settings compatibility and persisted selections.
- `src/test/java/use_case/saved_movies/SavedMoviesInteractorTest.java`: collection business rules and account validation.
- `src/test/java/interface_adapter/saved_movies/SavedMoviesControllerTest.java`: serialized edits, stale results, session changes, and presentation outcomes.
- `src/test/java/data_access/account/FileSavedMoviesDataAccessObjectTest.java`: CSV round trips, duplicate handling, account isolation, rename tracking, malformed data, and write failures.
- `src/test/java/view/SavedMoviesViewIntegrationTest.java`: details button states, optional card removal, busy/stale/error handling, and profile callbacks.
- `src/test/java/data_access/profile/`: saved-profile decorator integration alongside existing account-profile compatibility tests.
- `src/test/java/architecture/ApiCsvArchitectureTest.java`: inward dependency guards.

Teammates' existing subtitle-analysis, detection, search/filter, and profile-overview tests remain in the suite. See [TESTING.md](TESTING.md) for current verification commands and scope.

## Build and documentation

`pom.xml` contains the JSON dependency, Java 11 compilation, Checkstyle, and movie-owned formatting scope. `code/checkstyle` holds the Google rules, explicit legacy baseline, and configuration guide. Baselines protect specific pre-existing style violations without excluding entire files from checking.

The current written guides are [README.md](README.md), [DESIGN.md](DESIGN.md), and [TESTING.md](TESTING.md). Existing `.puml`, `.svg`, and PDF artifacts under `uml/` predate the merge and are marked historical in their [README](uml/README.md).
