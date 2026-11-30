# Movie API outputs and shared account storage

The merged `twang` feature supplies live movie search, selected-movie metadata, per-account saved movies, and two reusable outputs. The account, signup, login, logout, settings, profile, and subtitle-analysis implementations from `main` remain authoritative. Movie composition is installed through the existing `AppBuilder.addSearchMovieUseCase()` operation; `app.Main` keeps its original startup chain.

## OUTPUT 1 — Movie JSON interface

- **Contract:** `src/main/java/interface_adapter/movie_api/MovieJsonOutput.java`
- **Implementation:** `MovieJsonService`
- **Composition:** `MovieApiFactory.jsonOutput()`

```java
MovieApiFactory factory = MovieApiFactory.fromConfiguration();
MovieJsonOutput movies = factory.jsonOutput();
JSONObject results = movies.search("Minions");
JSONObject first = results.getJSONArray("items").getJSONObject(0);
JSONObject details = movies.details(first.get("id").toString());
```

Import `app.MovieApiFactory`, `interface_adapter.movie_api.MovieJsonOutput`, and `org.json.JSONObject`. These synchronous calls can perform network I/O; Swing callers must run them on a worker executor. Compose the provider outside business rules and inject the interface into outer-layer consumers.

`search(query)` returns `{"items": [...]}`. The `items` wrapper names the provider's search array; each item preserves its native fields. `details(id)` returns the native item object plus `ratings` from the separate report endpoint.

| Native API fields | Meaning |
| --- | --- |
| `id`, `name`, `releaseYear`, `itemTypeName` | Provider identity, title, year, and media category. Pass the returned `id` to details. Search returns movies only. |
| `overview`, `posterImage`, `genres` | Description, poster address, and genres when supplied. |
| `imdbId`, `tmdbId`, other nested fields | Provider metadata retained without renaming or inventing values. |
| `runtimeMinutes`, `runtimeSeconds`, `numRatings`, `numComments` | Optional runtime and community counts. These do not imply a movie-review score. |
| `topicItemStats` | Native trigger-topic statistics. |
| `ratings` | Native community reports; `[]` means a successful empty response, while `null` means reports were unavailable. |

Each call returns an independent JSON object. Entity data remains immutable plain Java maps/lists; `org.json`, HTTP, and Swing stay outside the application/entity layers. Inner-layer consumers use the typed search/details input, output, and data-access boundaries.

No matches produce `MovieNotFoundException` with message `movienotfound`. Invalid input, invalid responses, and service failures remain errors rather than selecting samples. Failure of reports alone retains available metadata and produces a separate report warning. Missing report data does not establish that a movie has no triggers.

## OUTPUT 2 — Embeddable Swing metadata panel

- **Component:** `src/main/java/view/MovieMetadataPanel.java`
- **Constructor:** `MovieMetadataPanel(MovieMetadataViewModel, MovieDetailsInputBoundary)`
- **Loading:** `showMovie(String providerId)`
- **Navigation:** `setBackAction(Runnable)`

```java
MovieMetadataViewModel model = new MovieMetadataViewModel();
MovieDetailsInputBoundary input = new MovieMetadataController(
    factory::details, model, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
MovieMetadataPanel panel = new MovieMetadataPanel(model, input);
panel.setBackAction(() -> cards.show(container, "search"));
container.add(panel, "movie metadata");
```

Create Swing views on the event-dispatch thread. Imports come from `interface_adapter.movie_details`, `use_case.movie_details`, `view`, `java.util.concurrent`, and `javax.swing`. Parent-owned card containers and navigation remain outside the panel.

`MovieFeature.install(...)` connects the existing search and profile movie-selection callbacks to this panel. The normal application uses its saving-enabled overload; the original five-argument installation and standalone metadata constructor remain usable without account-saving controls. Search and details requests run outside Swing's event thread and suppress superseded results. Poster loading uses `SwingWorker`. The UI uses `javax.swing` widgets, with `java.awt` layouts/events; no JavaFX or browser UI is introduced.

The summary displays the title, poster or placeholder, description, and **Details** with readable labels such as **Name**, **Release Year**, **Category**, **Genre**, and available runtime/community counts. Technical identifiers stay in OUTPUT 1. `MovieReportsPanel` owns **Community Trigger Reports**, column sizing, and the description viewer. Missing timing/severity values display as `-`. Left double-clicking a description opens its full read-only, word-wrapped text with vertical scrolling and no horizontal scrollbar.

The report panel can also be embedded separately and populated through `setReports(List<MovieWarning>)`. Report rendering does not replace teammates' subtitle analysis, review submission, or preference-filtering features.

## Save and remove movies

On **View details**, the bottom-right **Save this movie** button saves the displayed movie for the signed-in account. After the write succeeds, it becomes **Remove from saved**. On **My Profile**, each saved card has **Remove** below **View details**. Either removal route updates the same collection; a new account starts with an empty saved list. Saving and removal require login.

Saving uses the immutable movie already loaded into the details panel and makes no additional HTTP request. The saved CSV holds card metadata. Opening a saved card's **View details** still requests current metadata and reports from the API using its provider ID. The profile's preferences and reviews keep their existing provider behavior.

The reusable panel opts into account saving through `setSavedMoviesController(controller, viewModel)`. Other clients can use `SavedMoviesInputBoundary.load(movieId)`, `save(movie)`, and `remove(movieId)`; the output DTO contains the username, selected movie ID, saved flag, and current movie list. `MovieFeature` shares one controller and store between the details and profile controls. Unknown status, pending work, stale selections, and missing metadata disable the details action until it is safe to use. Write failures retain the last confirmed membership and display an error.

## Run and demonstrate

Run `src/main/java/app/Main.java` from IntelliJ with Java 11 or newer. Use the existing login/signup screens, search for `Minions`, and select **View details**. Logout, account editing, profile pictures, trigger settings, and their navigation retain `main`'s existing implementation.

Use the normal application to demonstrate the feature: search `Minions`, choose **View details**, inspect the metadata and report table, then double-click a description to read it in full. Use **Save this movie**, return through **Back to search** to **My Profile**, and verify both the card's **Remove** button and the details page's **Remove from saved** action. Existing settings/logout controls remain available.

Inspect backend JSON by debugging `MovieJsonUnitTest` for fixture responses or enabling `MovieApiLiveEndToEndTest` for actual provider responses. Set a breakpoint where the returned `JSONObject` is assigned; its native `id`, `topicItemStats`, and `ratings` fields remain available even though technical IDs are hidden in the friendly panel. The live test also verifies account/preference persistence using temporary files.

For a deterministic panel-only check, run `MovieFeatureIntegrationTest`, which installs the production movie facade with injected providers. There is no separate runnable movie inspector or demonstration application to maintain. See [TESTING.md](TESTING.md) for Maven commands and the live-test opt-in.

For debugging, stop in `DoesTheDogDieMovieDataAccessObject.request(...)` before `HttpClient.send(...)`, then inspect the response without displaying the API-key header. Inspect `MovieJsonService.search/details` return values for JSON. For CSV writes, use a breakpoint in the existing `FileUserDataAccessObject.saveTriggerProfile(...)` or its account-writing methods.

## API configuration

`MovieApiFactory.fromConfiguration()` selects the first nonblank value from:

1. Environment variable `DDD_API_KEY`.
2. JVM property `ddd.api.key`.
3. `DDD_API_KEY` in `~/.trigger-warning/api.properties`.
4. Bundled resource `/movie-api.properties` in `src/main/resources`.

The bundled shared credential remains in the project at the owner's request. Runtime overrides do not require editing Java source. IntelliJ's environment variable **name** is `DDD_API_KEY`; its **value** is the credential. `fromEnvironment()` deliberately requires only that environment variable. API website credentials are separate from local application accounts.

## Shared account and preference storage

The existing `main` DAO is the sole account/settings storage implementation. The normal application uses `users.csv` relative to IntelliJ's **Working directory**, with sibling `trigger_preferences.csv` and `profile_pictures/`. In this checkout the usual directory is `/Users/huimingwang/IdeaProjects/team-project`. The filename has not been changed to `user.csv`.

| Storage | Current `main` schema |
| --- | --- |
| `users.csv` | `username,password,profilePicturePath`; legacy `username,password` is accepted. |
| `trigger_preferences.csv` | `username,trigger,severity,response` |
| `profile_pictures/` | Images managed by the existing account-settings implementation. |
| `saved_movies.csv` | `username,movie_id,title,release_year,poster_url,genres,vote_average,overview` |

`TriggerPreferencesAdapter` implements `TriggerPreferencesDataAccessInterface` by delegating to the existing `TriggerProfileDataAccessInterface` on that same DAO. It supplies read, replacement, add/update, and removal operations without replacing teammates' persistence. Use existing categories from `getAvailableTriggerCategories()`; the current list is `spiders`, `blood`, `heights`, and `clowns`. Arbitrary native API topic IDs are not account categories. Selected preferences are written as rows; deselected entries can exist in memory but are omitted on disk and therefore absent after reload.

The preserved CSV implementation stores passwords as plain text, uses simple comma-separated fields, and does not support quoted commas or multiline field values. It does not persist account-creation timestamps or profile counters. General atomic replacement and coordinated concurrent writers are not added to the shared account/preferences writer. Neither store provides cross-device synchronization. These limitations are documented rather than changing teammates' code.

`FileSavedMoviesDataAccessObject` owns only the separate saved-movie table. It uses UTF-8 quoted CSV and atomic replacement, retaining the previous disk and memory snapshots if a write fails. The `genres` cell is a JSON array; an empty rating cell means unavailable. Rows are keyed by the existing username and movie ID. The file is ignored by Git and is located beside the normal application's account file in its working directory. Reopening the application reloads the collection; the login session itself remains memory-only. Valid rows for an absent account do not block startup, and an account must exist to read or edit its collection.

The existing account-settings implementation retains the same mutable `User` during an in-process username edit. The saved store observes that object and moves its movie rows to the new username on access. When the profile becomes visible again, its existing overview controller reloads the current account's collection. No extra account identifier or account-schema change is introduced.

`SavedMoviesProfileDataAccessObject` decorates the existing overview provider. Session, preference summaries, and reviews still delegate unchanged; only saved movies come from the persistent movie port. The normal application therefore displays real saved API items rather than sample movie cards. The profile view's narrow additions supply the removal callback; its other controls retain their existing implementation.

See [design](DESIGN.md), [file inventory](FILES.md), and [testing](TESTING.md). The [existing diagrams](uml/README.md) are historical and need revision before being used for the merged architecture.

The existing `Main` constructs the initial Swing UI outside the event-dispatch thread; it has been preserved as requested. Movie loading and save/remove operations use the configured worker/UI executors. Returning to the profile uses its existing overview controller to refresh saved cards and follow a username edit.
