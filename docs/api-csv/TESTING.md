# Test files and verification

The current Java 11 run of `mvn spotless:apply clean verify spotless:check`, with `DDD_LIVE_TEST=true` and no `DDD_API_KEY` environment variable, passed **230 tests, 0 failures, 0 errors, 0 skipped**. Checkstyle reported zero violations, and all **157 production/test Java files** passed Spotless. The application, metadata panel, native JSON interface, existing demo, and both live API workflows remain covered.

Tests are separate from production code under `src/test/java`. The movie backend has explicit `movie_api/unit`, `movie_api/integration`, and `movie_api/end_to_end` packages. CSV and Swing tests live beside the package they verify, with separate unit, integration, and end-to-end classes. There is no test code inside the demo or production use cases.

## Run in IntelliJ IDEA or Maven

Use a Java 11 SDK or newer and reload the Maven project after importing `pom.xml`. Right-click `src/test/java` and choose **Run All Tests**, or run:

```sh
mvn clean verify
```

This runs Checkstyle on production **and** test Java sources before compilation/tests. Live API tests are opt-in. Run the normal suite without `DDD_LIVE_TEST=true` for deterministic tests that do not require network access; having the bundled credential or a runtime override does not itself opt tests into the live API.

For the real API plus real CSV workflow, enable the live test. It uses `fromConfiguration()` like `Main`, including the bundled credential when no runtime override is supplied:

```sh
DDD_LIVE_TEST=true mvn -Dtest=MovieApiLiveEndToEndTest test
```

In IntelliJ, create a JUnit configuration for `movie_api.end_to_end.MovieApiLiveEndToEndTest` and add `DDD_LIVE_TEST=true` to its environment variables. An optional `DDD_API_KEY` override can select your own credential. This test searches the real API, retrieves real item details and reports, selects a returned trigger topic, saves it to actual CSV files in JUnit's temporary directory, reopens them, authenticates, changes the password, and removes/replaces/clears preferences. The report endpoint must succeed for this test to pass; a skipped live test is not evidence of a successful API call.

The runnable demonstration is separate: `src/main/java/app/MovieApiDemo.java`. It uses configured live credentials by default, just like `Main`; add `--backend` for a console-only live demo or explicitly use `--offline --backend` for sample data without network access. Unlike tests, the demo intentionally retains generated accounts in its displayed demo directory for inspection. Configuration precedence and IntelliJ setup are in [the guide](README.md#api-configuration-for-teammates-and-other-devices).

## Regression through the actual application

`src/test/java/app/MovieApiConfigurationTest.java` checks environment/JVM/file precedence, blank overrides, user-home paths with spaces/Unicode, missing configuration, malformed/unreadable files, and the mistake of using a literal key as an environment variable name. It also checks `resolveKey` fallback to the bundled classpath resource and precedence of runtime values over that resource. Runtime-only `configuredKey` tests use synthetic values and temporary home directories.

`src/test/java/app/AppBuilderApiIntegrationTest.java` composes the same existing signup/login/search/details panels as `Main`, using `AppBuilder.buildContent()` without creating a frame. It drives the login and search controls, selects a `Minions` result, checks its description/metadata, and returns to search. Local HTTP fixtures also check that a rejected key produces an actionable error and a successful empty response produces no-movies rather than sample results.

Its opt-in live test uses `MovieApiFactory.fromConfiguration()` and the same `Minions` UI chain against the official API. To run it with your configured runtime credentials:

```sh
DDD_LIVE_TEST=true mvn -Dtest=AppBuilderApiIntegrationTest test
```

Both live workflows use `fromConfiguration()`, so they can use the bundled resource or a per-user override without `DDD_API_KEY` being set. Supplying the environment variable also works and takes precedence. All application tests use separate temporary account CSV files; they do not alter the user's project CSV.

## Coverage by function and test level

| Capability | Unit tests | Integration tests | End-to-end tests |
| --- | --- | --- | --- |
| Search validation, native response, filters | `SearchMovieInteractorTest`, `MovieJsonUnitTest`, `MovieMappingUnitTest`, existing `MovieFilterTest` | `MovieHttpIntegrationTest`; `SearchMovieAdaptersTest` checks async adapter dispatch | `MovieApiLiveEndToEndTest` calls the official search endpoint; `MovieApiDemoEndToEndTest` drives the existing search button |
| Selected movie details and report mapping | `MovieDetailsUnitTest`, `MovieMappingUnitTest`, `MovieJsonUnitTest` | `MovieHttpIntegrationTest` exercises real Java HTTP against a loopback fixture server | `MovieApiLiveEndToEndTest` calls item/details/report endpoints and publishes the retrieved movie through the controller/presenter/view-model/panel chain |
| Reusable metadata panel and navigation | `MovieMetadataControllerTest` checks state and latest-request behavior | `MovieMetadataPanelIntegrationTest` verifies friendly details and missing-value presentation; `MovieReportDescriptionTest` checks long wrapped text, left-double-click callbacks, ignored clicks/blank areas, sorted/reordered tables, and header/content font metrics without opening a headless dialog | `MovieApiDemoEndToEndTest` searches, selects a result, opens details, returns, and exercises a missing title; the live E2E also supplies real API data to the metadata panel |
| CSV field encoding and parsing | `CsvFileUnitTest` | `FileUserDataAccessObjectTest` uses actual temporary files | `AccountCsvEndToEndTest` traverses existing account use cases and reloads CSV |
| Login, password editing, preference editing and isolation | Entity/validation paths in `FileUserDataAccessObjectTest` | `FileUserDataAccessObjectTest`; `ProfileCsvIntegrationTest` verifies selected CSV preferences reach the existing profile adapter | `AccountCsvEndToEndTest`, `MovieApiDemoEndToEndTest`, and `MovieApiLiveEndToEndTest` persist and reopen account/preferences files |
| Clean Architecture boundary placement | `ApiCsvArchitectureTest` checks source-level boundary rules | Normal compilation validates port implementations | Both public outputs compose the same use cases in the demo/live tests |

Existing subtitle-analysis, caption-parsing, detector, profile-overview, and filtering tests remain in the full Maven suite. Their inclusion checks that the integration preserves those teammates' existing behavior. The suite does not claim to complete or test success for inherited TODO logout, upload, review, or settings screens.

## Edge cases deliberately exercised

Movie tests cover empty/null/overlong queries, no matches, media-type filtering, encoded query characters, invalid and mismatched IDs, duplicate identities, malformed JSON, missing/null/optional fields, nested native values, defensive copies, integer/number conversion, report identity checks, positive versus negative reports, unknown times/severities, partial report availability, response limits, HTTP failures, redirects, timeouts, and asynchronous results arriving out of order. Transport-failure scenarios use the local fixture server so tests can reliably reproduce failures without burdening the live API.

CSV tests cover every enum and selection-state combination, add/update/remove/clear, user isolation, immutable list/snapshot behavior, Unicode, quotes, commas, CR/LF and multiline records, UTF-8 BOM, legacy account headers, malformed headers/rows/quotes, duplicates, missing users, invalid enum and boolean values, negative profile counts, creation-time/statistic preservation across password changes, failed-write rollback of memory and disk state, temporary-file cleanup, aliases, directories, and symbolic links. Tests write to JUnit `@TempDir`, not the tracked project `users.csv`.

## Verification scope

The verified suite includes the actual application login → `Minions` search → selected metadata panel chain against the live API, and the JSON/account/preferences round trip through real temporary CSV files. The panel tests cover friendly labels, hidden IDs with unchanged native data, runtime units, missing values, long/empty descriptions, word wrapping, click filtering, sorted/reordered tables, and column sizing at different font sizes.

A packaged-JAR smoke run cleared the environment key, supplied a fresh empty user home and no JVM key, then used `fromConfiguration()` to search the live API for `Minions`: it returned 18 movie matches. This verifies that the bundled resource works without a per-user configuration file.

`AppBuilderApiIntegrationTest` also passed with `DDD_API_KEY` absent from the environment and a per-user configuration file supplied. A manual `app.MovieApiDemo --backend` run used that configuration path, retrieved live JSON, and passed CSV persistence checks in an isolated temporary directory. Tests use temporary account files and do not overwrite working-directory account data.

Rerun locally to produce current reports in `target/surefire-reports`; live API availability and data can change. The normal suite leaves live tests skipped unless explicitly enabled as described above.

## Project-wide CSC207 Checkstyle

`pom.xml` binds Checkstyle's `check` goal to Maven `validate`, with `includeTestSourceDirectory=true`, failure on warnings, Checkstyle **10.26.1**, and `maven-checkstyle-plugin` **3.6.0**, matching the course-notes project configuration. The Google rules and empty suppressions file are under `code/checkstyle`.

The package-name rule deliberately permits the project's established underscore package names (`data_access`, `use_case`, `interface_adapter`) so enforcing style does not rename teammates' packages. No Java-file subset or broad suppression hides violations. Existing files received formatting/Javadoc changes as required to make the requested project-wide check applicable.

```sh
mvn validate                 # enforce style across all production and test Java
mvn spotless:apply           # apply course Google Java Format 1.17.0 formatting
mvn clean verify             # enforce style, compile, and run the full suite
```

Formatting is not a substitute for functional testing. Checkstyle checks style; the unit, HTTP, Swing, and disk tests check behavior. Test names and assertions, not a test-count target, define coverage. The suite combines levels where they add evidence; it does not duplicate each trivial getter into three nearly identical tests.
