# Tests and verification

## Saved-movie extension verified on 2026-11-30

- `mvn clean verify spotless:check`: 249 passed; two opt-in live tests skipped.
- `DDD_LIVE_TEST=true mvn verify spotless:check`: 251 passed, zero failures/errors/skips.
- Checkstyle scans the entire project; all 74 movie-owned source/test files pass scoped formatting.
- Java 11 Javadoc validation passed for 53 movie-owned production files, including private methods.
- End-to-end child JVMs verify both removal routes, button order, restart persistence, account
  isolation, username editing through the actual settings UI, and zero extra API calls for saving.
- The live application scenario saves and removes an actual API result in temporary storage.
- 112 protected main source/test files remain byte-for-byte unchanged. The profile view has only
  the requested callback/card additions, keeping its existing four-space style and other controls.
- Local `users.csv`, `trigger_preferences.csv`, and `saved_movies.csv` contents are unchanged;
  the first two files' existing user edits are excluded from feature commits. Eight existing stashes
  remain. The local source backup is `codex/twang-before-saved-movies-517887d`.

## Previous merge verification on 2026-11-30

The figures in this section describe `e60f978` before saved-movie controls were added. They are historical baseline results, not a test count for the current extension; use the current Maven reports for that count.

- Merge source: local `main` at `b86da8a`, merged into `twang` in `e60f978`.
- `mvn clean verify spotless:check`: 186 passed, two explicitly opt-in live tests skipped.
- `DDD_LIVE_TEST=true mvn verify spotless:check`: 188 passed, zero failures/errors/skips.
- Both builds passed project-wide Checkstyle and formatting for all 58 movie-owned source/test files.
- Java 11 Javadoc validation passed for 42 movie-owned production files, including private methods.
- Compared 107 protected production files and all six original test files byte-for-byte with `main`;
  none changed. `Main.java` is unchanged. Existing account/settings/logout composition methods in
  `AppBuilder` are retained; only movie composition and its test entry points were added there.
- Account, trigger-preference, and local saved-movie CSV contents were preserved. All eight existing
  stashes remain. The local backup branch is `codex/twang-before-main-b86da8a`.

The explicit legacy Checkstyle baseline preserves existing protected-main style violations rather
than reformatting teammates' code. It does not exempt new movie files or exclude files from scanning.
These results verify the tested flows; the inherited storage/profile limitations in the integration
guide still apply.

Tests are separate from production code under `src/test/java`. Use Java 11 or newer, reload the Maven project after pulling build changes, and run:

```sh
mvn clean verify spotless:check
```

This runs project-wide Checkstyle, compiles production/tests, runs the normal suite, and checks formatting of movie-owned files. Live API tests are skipped unless explicitly enabled. Actual counts and failures are recorded in `target/surefire-reports`; counts from the pre-merge implementation are not evidence for this version.

## Official API checks

```sh
DDD_LIVE_TEST=true mvn -Dtest=MovieApiLiveEndToEndTest,AppBuilderApiIntegrationTest test
```

For IntelliJ JUnit run configurations, add environment variable `DDD_LIVE_TEST=true`. The tests use `MovieApiFactory.fromConfiguration()`, including the bundled credential or optional runtime override. Setting `DDD_API_KEY` alone does not enable live tests.

`MovieApiLiveEndToEndTest` searches the official API, reads native details/reports, and sends a retrieved movie through the metadata presentation path. It separately verifies account creation, reload, login, password change, and preference editing through the unchanged shared account provider. Account preference categories are selected from `main`'s supported list; API topic identifiers are verified as native output, not inserted as unsupported account categories.

`AppBuilderApiIntegrationTest` exercises the same movie composition installed by the normal application. Local HTTP fixtures cover deterministic successful searches, empty results, and authentication failures. Its opt-in live case uses real movie search/details through the existing UI controls. A skipped live test does not demonstrate a successful external API call.

## Coverage and boundaries

| Capability | Relevant tests | Evidence |
| --- | --- | --- |
| Search input, filters, and native results | `SearchMovieInteractorTest`, `MovieFilterTest`, `MovieJsonUnitTest`, `MovieMappingUnitTest` | Validation, filter behavior, provider mapping, and native-field output. |
| HTTP search/details/reports | `MovieHttpIntegrationTest` | Actual Java HTTP against loopback fixtures, including failures and response limits. |
| Selected identity and JSON output | `MovieDetailsUnitTest`, `MovieJsonUnitTest` | ID validation, application outcomes, independent JSON objects, and native nested values. |
| Async controller decoration | `SearchMovieAdaptersTest`, `MovieMetadataControllerTest` | Worker/UI dispatch and suppression of superseded results. |
| Swing summary and extracted report child | `MovieMetadataPanelIntegrationTest`, `MovieReportDescriptionTest` | Friendly details, placeholders, navigation, report rows, wrapped full text, ignored clicks, sorting/reordering, and font-aware column sizing. |
| Shared account/settings CSV | `FileUserDataAccessObjectTest`, `ProfileCsvIntegrationTest` | Current schemas, legacy accounts, profile-picture retention, selected-preference reload, category validation, and user isolation. |
| Account use-case disk round trip | `AccountCsvEndToEndTest` | Existing login/password operations and preference adapter calls across temporary file reloads. |
| Facade panel installation | `MovieFeatureIntegrationTest` | Search, selected details, and Back navigation using the production facade and injected providers. |
| Main composition and real API | `AppBuilderApiIntegrationTest`, `MovieApiLiveEndToEndTest` | Login/search/details navigation; official API checks when opted in. |
| Saved collection business rules | `SavedMoviesInteractorTest` | Login, valid selections, membership, duplicate-safe save/removal, and immutable output. |
| Saved UI/presentation | `SavedMoviesControllerTest`, `SavedMoviesViewIntegrationTest` | Ordered writes, stale/session checks, save/remove labels, failure/retry state, optional callbacks, and profile refresh. |
| Saved-movie CSV | `FileSavedMoviesDataAccessObjectTest`, saved-profile integration tests | Persistent metadata, per-user isolation, removal, reload, rename tracking, malformed input, and failed-write rollback. |
| Source dependency direction | `ApiCsvArchitectureTest` | Application/entities do not depend on concrete HTTP, JSON, or Swing details. |

Existing main tests for captions, subtitle analysis, detection, filters, and profile overview remain part of normal verification. They cover the inherited behavior they exercise; passing them is not a claim that every inherited feature or error path is complete.

## Edge cases

Movie tests cover null/blank/overlong searches, no matches, mismatched item identities, movie-type filtering, optional or malformed provider fields, independent nested output, missing timing/severity, partial report retrieval, HTTP failures, rate limits/timeouts, response bounds, and stale asynchronous results. Swing tests verify full descriptions without horizontal scrolling and selection after column reordering or row sorting.

Saved-movie tests cover duplicate IDs without duplicate rows, repeated removal, account isolation, disk reload, optional metadata, quoted commas/newlines/Unicode, malformed headers/records, missing accounts, immutable collection snapshots, failed writes, pending duplicate clicks, and stale selections. The collection follows in-process username changes made by the existing account-settings provider. Full application child-process scenarios exercise details save/removal, profile-card removal, reopening stored collections, and the preserved settings/logout flow.

Account compatibility tests target the existing shared format: legacy two-column account input; current profile-picture field; every severity/response option; replacement, add/update, removal, and clearing; missing accounts; supported/unsupported categories; duplicate or null selections; defensive adapter snapshots; and independent application usernames. Deselected preferences can remain in memory but are omitted from the main provider's CSV, so tests must not require their persistence after reload.

All automated account writes use temporary test directories or an isolated subprocess working directory. They must not overwrite project account files. Tests do not claim quoted multiline parsing, timestamp/statistics storage, arbitrary API categories, or general atomic-write guarantees for the unchanged account/settings writer. The separate saved-movie table has its own quoting and atomic-replacement tests.

## Demonstrate through Main and tests

Run `app.Main`, log in through the existing account screen, search `Minions`, open **View details**, and inspect the summary and report table. Double-click a report description to read its complete wrapped text, then use **Back to search**. Click **Save this movie**, return to **My Profile**, and check the card's **Remove** button beneath **View details**. Reopen the details page to check **Remove from saved**; both actions edit the same persisted collection. Existing settings/logout navigation remains available in the same application.

For backend inspection, debug `MovieJsonUnitTest` and inspect its returned JSON objects. Enable `MovieApiLiveEndToEndTest` to inspect actual provider responses and verify the shared account/preferences CSV round trip in temporary storage. `MovieFeatureIntegrationTest` verifies the reusable panels through the production installation facade without introducing another runnable application.

Use an existing test account or a disposable working directory for manual account changes; the normal application writes its configured local CSV files. Automated tests supply isolated storage. Configuration and application entry points are in [README.md](README.md).

## Checkstyle and formatter scope

Checkstyle **10.26.1** with the CSC207-aligned Google rules scans all production and test Java during Maven `validate`. The established underscore package names remain supported.

Protected files copied from `main` retain their original bytes. Their existing violations have explicit baseline entries identifying file, check or module ID, line, and column where reported; entire files are not excluded. New violations outside those exact baseline locations still fail validation. `AppBuilder` and the narrowly extended `ProfileOverviewView` retain the existing four-space style using indentation-specific exceptions. Other checks continue to apply to their new code, and only preserved legacy locations are baselined. Any baseline update should be reviewed with the corresponding source change rather than expanded to hide unrelated warnings.

Spotless uses Google Java Format for movie-owned files only. Do not broaden its scope or run an unrelated global reformat when merging teammate code.

```sh
mvn validate                 # Checkstyle across main and test Java
mvn spotless:check           # check the movie-owned formatting scope
mvn spotless:apply           # format only that configured movie-owned scope
mvn clean verify             # style, compilation, and normal tests
```

Formatting and Checkstyle verify style, while unit, HTTP, Swing, and disk tests verify behavior. Read current Maven reports for final results and distinguish skipped live checks from completed ones.
