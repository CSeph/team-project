# Contribution file inventory

Paths below are relative to the repository. Added files include replacements for obsolete previously untracked work; none were pushed. Existing constructors, account ports, search filters, and the account-profile overview responsibility are preserved.

## Added production files

| Path | Contribution |
| --- | --- |
| `src/main/resources/movie-api.properties` | Tracked shared project API credential, committed at the owner's request; last fallback loaded from the classpath and packaged in the JAR. |
| `src/main/java/app/MovieApiFactory.java` | Composition root for configured live providers, explicit demo/test samples, existing search, new details, and **OUTPUT 1**; resolves environment/JVM/per-user overrides before a bundled classpath credential; `fromEnvironment()` remains environment-only. |
| `src/main/java/app/MovieApiDemo.java` | Standalone Run-in-IntelliJ demo with existing search panel, **OUTPUT 2**, native JSON inspector, and real CSV verification; configured live mode by default, explicit `--offline`, and optional `--backend`. |
| `src/main/java/data_access/movie/DoesTheDogDieMovieDataAccessObject.java` | Implements search/details provider ports using the official API; transport validation, limits, partial-report handling, and rejection of malformed credentials before HTTP header construction. |
| `src/main/java/data_access/movie/MovieJsonMapper.java` | Maps native provider fields into immutable entities and available report times without introducing JSON dependencies into inner layers. |
| `src/main/java/entity/movie/MovieWarning.java` | Immutable positive report value with category/report identity and optional timing/severity. |
| `src/main/java/interface_adapter/movie_api/MovieJsonOutput.java` | **OUTPUT 1 public interface** returning native-field JSON for search/details. |
| `src/main/java/interface_adapter/movie_api/MovieJsonService.java` | Per-call JSON presentation through existing/new application input/output ports. |
| `src/main/java/use_case/movie_details/MovieDetailsInputBoundary.java` | Input port for loading a selected provider identity. |
| `src/main/java/use_case/movie_details/MovieDetailsDataAccessInterface.java` | Application-owned details provider port. |
| `src/main/java/use_case/movie_details/MovieDetailsOutputBoundary.java` | Output port for a details DTO or failure. |
| `src/main/java/use_case/movie_details/MovieDetailsOutputData.java` | Immutable typed details response. |
| `src/main/java/use_case/movie_details/MovieDetailsInteractor.java` | Input validation, provider invocation, identity verification, and presentation coordination. |
| `src/main/java/interface_adapter/movie_details/MovieMetadataController.java` | Input-port decorator with worker/UI injection and latest-selection handling. |
| `src/main/java/interface_adapter/movie_details/MovieMetadataPresenter.java` | Application output to observable presentation state. |
| `src/main/java/interface_adapter/movie_details/MovieMetadataViewModel.java` | Loading, error, and immutable movie state without Swing imports. |
| `src/main/java/view/MovieMetadataPanel.java` | **OUTPUT 2 public embeddable panel** with friendly details, compact report columns, dashes for missing times/severity, and a full-description dialog on left double-click; native JSON stays unchanged. |
| `src/main/java/view/PosterImages.java` | Bounded asynchronous poster retrieval and fallback with stale-result protection. |
| `src/main/java/view/MovieApiAttribution.java` | Reusable visible provider attribution and website link. |
| `src/main/java/data_access/account/CsvFile.java` | UTF-8 quoted CSV parsing/encoding and atomic table replacement. |
| `src/main/java/use_case/account/TriggerPreferencesDataAccessInterface.java` | Preference read/replace/add/remove port for teammate settings use cases. |
| `src/main/java/use_case/search_movie/MovieNotFoundException.java` | Distinguishes no matching movie with the agreed `movienotfound` message. |

## Existing files with behavior or integration changes

| Path | Change and reason |
| --- | --- |
| `src/main/java/app/AppBuilder.java`, `app/Main.java` | Connect the configured live provider and metadata card to existing search/profile selection callbacks; no automatic sample fallback. Adds testable provider injection and frame-free `buildContent()` composition. |
| `src/main/java/entity/movie/Movie.java` | Adds immutable native API data and report snapshots while retaining the existing constructor/getters. |
| `src/main/java/use_case/search_movie/MovieResult.java` | Retains native fields in the existing search response model and preserves the old constructor. |
| `src/main/java/use_case/search_movie/SearchMovieInteractor.java` | Meaningful input/errors, machine-readable not-found distinction, and native result mapping; provider failures keep their actionable message, with a safe fallback for null/blank messages. Existing filter strategies remain in use. |
| `src/main/java/use_case/search_movie/SearchMovieInputData.java` | Copies the caller's filter list defensively so later edits cannot change a submitted request. |
| `src/main/java/use_case/search_movie/filter/MinRatingFilter.java` | Requires an available finite movie rating before applying the existing minimum-rating strategy. |
| `src/main/java/use_case/mainpage_overview/MovieDataAccessException.java` | Adds a cause constructor so adapters retain diagnostics behind the existing exception contract. |
| `src/main/java/use_case/search_movie/SearchMovieOutputBoundary.java` | Backward-compatible default failure-code method for JSON consumers. |
| `src/main/java/interface_adapter/search_movie/SearchMovieController.java` | Adds an asynchronous injection constructor and input-port decorator without removing the old constructor or filter methods. |
| `src/main/java/view/SearchMovieView.java` | Keeps existing result/filter/profile behavior; adds integration hooks, identifiers for UI tests, data-source labeling, and live-score availability handling. |
| `src/main/java/view/MovieCardPanel.java` | Uses returned poster URLs asynchronously, keeps its details callback, and renders missing ratings honestly. |
| `src/main/java/data_access/account/FileUserDataAccessObject.java` | Preserves all account ports; implements robust CSV/profile restoration and the preference port with atomic per-table commits. |
| `src/main/java/entity/account/User.java` | Adds a restoration constructor so reloading/changing passwords does not reset the profile. |
| `src/main/java/entity/TriggerProfile.java` | Adds validated restoration of original creation time/statistics. Existing profile API remains. |
| `src/main/java/entity/TriggerPreference.java` | Exposes selection state for persistence; uses the existing enums. |
| `src/main/java/data_access/profile/LoggedInUserProfileDataAccessObject.java` | Reads actual selected persisted preferences through the existing account port; reviews/saved movies retain their existing provider. |
| `pom.xml` | Adds `org.json`, course-aligned Checkstyle across main/tests, and the Google formatter. |
| `.idea/checkstyle-idea.xml` | Aligns the IntelliJ Checkstyle plugin configuration with engine 10.26.1 and production/test scope. |
| `.gitignore` | Ignores runtime preference CSV and environment files. The existing tracked `users.csv` remains tracked; this configuration fix preserves its current contents, including data created by application runs. |

The credential fallback preserves the API/CSV output interfaces and DTOs. The shared project credential is stored in the tracked resource and is readable to repository users; runtime overrides are optional. The value is not duplicated in Java source or these documents.

All other tracked Java changes are project-wide style/Javadoc changes for the requested Checkstyle enforcement, plus updates to existing tests required by the intentional integration/error behavior. They do not implement teammates' unfinished logout, upload, review, or settings screens.

## Separate test files

- `src/test/java/movie_api/unit/MovieDetailsUnitTest.java`
- `src/test/java/movie_api/unit/MovieJsonUnitTest.java`
- `src/test/java/movie_api/unit/MovieMappingUnitTest.java`
- `src/test/java/movie_api/integration/MovieHttpIntegrationTest.java`
- `src/test/java/movie_api/end_to_end/MovieApiLiveEndToEndTest.java`
- `src/test/java/data_access/account/CsvFileUnitTest.java`
- `src/test/java/data_access/account/FileUserDataAccessObjectTest.java`
- `src/test/java/data_access/account/AccountCsvEndToEndTest.java`
- `src/test/java/data_access/profile/ProfileCsvIntegrationTest.java`
- `src/test/java/interface_adapter/movie_details/MovieMetadataControllerTest.java`
- `src/test/java/interface_adapter/search_movie/SearchMovieAdaptersTest.java`
- `src/test/java/view/MovieMetadataPanelIntegrationTest.java`
- `src/test/java/view/MovieReportDescriptionTest.java` — headless description callbacks, long/wrapped text, click edge cases, sorting/reordering, and font-aware table sizing.
- `src/test/java/app/MovieApiConfigurationTest.java` — runtime credential precedence, user-home file lookup, missing/blank/malformed settings, environment-name regression, and bundled fallback resolution.
- `src/test/java/app/AppBuilderApiIntegrationTest.java` — actual application login/search/details/back chain, local HTTP failures/empty response, and opt-in live `Minions` regression.
- `src/test/java/app/MovieApiDemoEndToEndTest.java`
- `src/test/java/architecture/ApiCsvArchitectureTest.java`

Existing tests under `use_case/search_movie`, `use_case/profile_overview`, and the subtitle-analysis/detection packages remain part of the full suite. See [TESTING.md](TESTING.md) for coverage and commands.

## Style and documentation files

`code/checkstyle/google_checks.xml` and `code/checkstyle/checkstyle-suppressions.xml` contain the project-wide course-aligned rules. `code/checkstyle/README.md` explains Maven/IntelliJ setup, and `.idea/checkstyle-idea.xml` selects the matching project rules in the IDE. `docs/api-csv/README.md`, `DESIGN.md`, `TESTING.md`, and this inventory explain outputs, integration, reasoning, and validation. Five `.puml` sources and five `.svg` diagrams in `docs/api-csv/uml` cover feature design, cross-layer calls, and the whole project; `Movie-API-Architecture.pdf` collects them.

The separate local warnings review is kept outside the repository. It describes the remaining teammate placeholders and storage/API limits.
