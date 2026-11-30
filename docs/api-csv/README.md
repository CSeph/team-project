# Toby movie API and CSV outputs

The movie backend plugs into the existing search flow and supplies selected-movie metadata. Teammates can consume **OUTPUT 1**, a native-field JSON interface, or **OUTPUT 2**, an embeddable Swing panel. Account credentials and trigger settings remain accessible through the existing account ports and the preference persistence port. The account-profile overview use case keeps its existing purpose.

## OUTPUT 1 Movie JSON through an interface

**Public contract:** `src/main/java/interface_adapter/movie_api/MovieJsonOutput.java`<br>
**Implementation:** `MovieJsonService` in the same package<br>
**Composition:** `app.MovieApiFactory.jsonOutput()`

```java
MovieApiFactory factory = MovieApiFactory.fromConfiguration();
MovieJsonOutput movies = factory.jsonOutput();
JSONObject results = movies.search("Inception");
JSONObject first = results.getJSONArray("items").getJSONObject(0);
JSONObject selected = movies.details(first.get("id").toString());
String name = selected.optString("name", "Unknown title");
String overview = selected.optString("overview", "No description supplied");
```

Import `app.MovieApiFactory`, `interface_adapter.movie_api.MovieJsonOutput`, and `org.json.JSONObject`. These calls are synchronous and may perform network I/O. Run them on a worker executor when called from Swing. The factory is the composition root; inject the resulting interface into a teammate's outer-layer class rather than constructing an HTTP adapter inside a use case.

`search(query)` returns `{"items": [...]}`. The provider's search endpoint returns an array; `items` is the facade's named wrapper. Each item keeps its native provider keys and nested values. `details(id)` returns the native item object and adds `ratings`, containing the native array from the separate `/items/{id}/ratings` endpoint. The item fields are not renamed to a second schema.

| Native key or group | Meaning and handling |
| --- | --- |
| `id`, `name`, `releaseYear`, `itemTypeName` | Provider identity, displayed title, year, and media type. Search is restricted to movies. Pass the returned `id` to details; sample IDs and live IDs are separate datasets. |
| `overview`, `posterImage` | Description and poster URL when supplied. Missing values remain absent or null according to the provider response; the panel uses a placeholder. |
| `genres`, `imdbId`, `tmdbId` | Provider metadata where present. Extra provider fields and nested objects are retained. |
| `runtimeMinutes`, `runtimeSeconds`, `numRatings`, `numComments` | Provider values where present. No runtime or aggregate movie-review score is invented. |
| `topicItemStats` | Native trigger-topic statistics where supplied by the details endpoint. |
| `ratings` | Native community reports, including `topicId`, `itemId`, `yes`, and any supplied position, safe-position, severity, or description fields. `[]` means a successful empty report response; `null` means report retrieval was unavailable. |

Every call returns a fresh `JSONObject`; editing it does not alter another caller's results. Native maps and lists stored in the movie entity are immutable snapshots. The application and entity layers do not import `org.json`, HTTP, or Swing. A class inside the application layer should consume `SearchMovieDataAccessInterface` or `MovieDetailsDataAccessInterface` and the typed DTOs/entities rather than `JSONObject`.

No movie matches raises `MovieNotFoundException`, whose message is `movienotfound`. Bad input, unavailable service, malformed data, and mismatched identities produce an error rather than silently returning unrelated movies. If only community-report retrieval fails, metadata is retained and `ratings` is null; the panel separately exposes the report warning. A successful metadata response cannot establish that a movie is free of triggers.

## OUTPUT 2 Ready to embed movie metadata panel

**Public component:** `src/main/java/view/MovieMetadataPanel.java`<br>
**Constructor:** `MovieMetadataPanel(MovieMetadataViewModel, MovieDetailsInputBoundary)`<br>
**Loading entry point:** `showMovie(String providerId)`<br>
**Navigation hook:** `setBackAction(Runnable)`

Compose this on the Swing event-dispatch thread:

```java
MovieMetadataViewModel model = new MovieMetadataViewModel();
MovieDetailsInputBoundary input = new MovieMetadataController(
    factory::details, model, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
MovieMetadataPanel panel = new MovieMetadataPanel(model, input);
container.add(panel, "movie metadata");
searchView.setMovieSelectedAction(id -> {
  cardLayout.show(container, "movie metadata");
  panel.showMovie(id);
});
panel.setBackAction(() -> cardLayout.show(container, "search"));
```

Imports are in `interface_adapter.movie_details`, `use_case.movie_details`, `view`, `java.util.concurrent`, and `javax.swing`. `container`, `cardLayout`, and `searchView` belong to the teammate's existing UI. The panel owns no frame and creates no login or profile-settings screen. The controller injects worker/UI executors, clears stale content at selection time, and publishes only the latest request. Poster retrieval is asynchronous.

The panel displays the movie title, description, poster or placeholder, and a **Details** section with readable labels: **Name**, **Release Year**, **Category**, **Genre**, **Runtime**, and available **Community Ratings** / **Community Comments** counts. Internal movie IDs, IMDb/TMDB IDs, and raw API field names are kept out of these display details. They remain available through OUTPUT 1 and the existing native JSON tab in the demo.

**Community Trigger Reports** uses the headers **Trigger**, **Start**, **Safe Resume**, **Severity**, and **Description**. The three short timing/severity columns fit their headers and values with padding, leaving space for the trigger name and description. Missing times and severities display as `-`; their entity/native JSON values are unchanged. Double-click a **Description** cell with the left mouse button to open the complete report in a modal window. The text is read-only and word-wrapped, with vertical scrolling and no horizontal scrollbar. Single/right clicks, other columns, and empty table areas do not open it.

These report rows are ready for a teammate's fuller timeline integration; this work does not replace the separate subtitle-analysis or preference-filtering flows. Friendly labels and dashes are presentation choices in OUTPUT 2, while OUTPUT 1 preserves the native API schema.

`AppBuilder.addMovieMetadataUseCase()` connects the existing search and saved-movie selection callbacks to this panel. `SearchMovieView`, `MovieCardPanel`, existing filters, and account-profile navigation are reused. `Main` and `AppBuilder` use the configured live API. They never silently substitute the sample catalogue when credentials are missing; configuration and service errors are displayed as errors.

## Access backend JSON and IDs

Use `MovieJsonOutput.search(query)` and `details(id)` from Java, or open **OUTPUT 1 — native JSON** in the existing `app.MovieApiDemo`. The JSON keeps native identifiers such as `id` and any supplied `imdbId`/`tmdbId`, although the friendly movie panel does not display them. Neither the output interface nor native field names changed.

## Run Main in IntelliJ IDEA

Open `src/main/java/app/Main.java` and click the green Run icon beside `main` with a Java 11 SDK or newer. The checkout includes a shared project API credential in **`src/main/resources/movie-api.properties`**, so a default checkout needs no separate key setup. The factory loads this resource from the classpath, including when it is packaged in the project JAR.

Sign in using an existing local application account (the API website login is separate), search **`Minions`** using the existing search panel, then select a result to open its metadata page. This queries the live API rather than the sample catalogue. A valid empty API response produces the normal no-movies result; authentication and service failures are reported as errors.

## API configuration for teammates and other devices

`MovieApiFactory.fromConfiguration()` uses `resolveKey` to select the first nonblank credential in this order:

1. Environment variable **`DDD_API_KEY`**.
2. JVM system property **`ddd.api.key`** (for example, the IntelliJ VM option `-Dddd.api.key=your-own-api-key`).
3. UTF-8 file **`~/.trigger-warning/api.properties`**, property **`DDD_API_KEY`**.
4. Bundled classpath resource **`/movie-api.properties`**, tracked as **`src/main/resources/movie-api.properties`**.

The bundled credential is committed at the project owner's explicit request and is readable to repository users. Pulling the project supplies this shared default. You can optionally use your own credential through any of the first three settings, without editing the bundled resource or Java source.

For an optional per-user file override, create the file under your home directory:

```properties
DDD_API_KEY=your-own-api-key
```

Keep a per-user override private to its OS account; on macOS/Linux, file permissions `600` are suitable. An environment variable or JVM property takes precedence over that file, so remove or correct an old override if authentication fails despite a valid bundled credential. `fromEnvironment()` remains available for callers that deliberately require the environment variable alone; it does not use the bundled fallback.

In **Run > Edit Configurations**, an environment variable has **Name** `DDD_API_KEY` and **Value** your chosen key. The Java expression `System.getenv("DDD_API_KEY")` looks up that variable name; its quoted argument is not a place to paste the key itself. The configuration loader handles overrides for both entry points.

Runtime overrides belong to their process/device/OS account, while the bundled default travels with the repository and packaged resource. API configuration is separate from the application's local user/login CSV data described below.

## Run the standalone demo in IntelliJ IDEA

1. Open `src/main/java/app/MovieApiDemo.java` and click Run. It uses the same configured live API as `Main`: optional runtime overrides first, then the bundled shared credential.
2. Open **OUTPUT 2 — panels**, search `Minions` or `Inception`, and choose **View details**. Verify the metadata page, poster fallback, trigger report rows, and **Back to search**. Try a nonexistent title and a blank query. The minimum-rating control is disabled for live API mode because this provider supplies no movie-review score.
3. Open **OUTPUT 1 — native JSON**, choose **Search JSON**, inspect `items`, then choose **Details JSON** using the populated provider ID. Expand or copy `topicItemStats` and `ratings` to show that native field names are retained.
4. Open **CSV persistence demo** and click **Run CSV persistence demo**. The result reports save/reopen/login, old-password rejection, password editing, preference add/remove/update, and isolation between two generated usernames. It prints the exact file paths.
5. To run without Swing, add program argument **`--backend`**. This prints both JSON outputs and performs the same real CSV verification using the configured live API.
6. To deliberately use sample data without credentials or network access, add **`--offline`**. Combine **`--offline --backend`** for a console-only sample demonstration. Only this explicit flag selects samples; the normal application does not automatically fall back to them.

Optional variable `TRIGGER_DEMO_DATA_DIR` selects an absolute or relative demo storage directory. For a breakpoint, place one in `DoesTheDogDieMovieDataAccessObject.request(...)` on the line that sends the HTTP request. Use Debug and inspect the path/request URI and response body after stepping over the send. Avoid exposing the API-key header in screenshots. A second breakpoint on `CsvFile`'s `Files.move(...)` line shows a temporary CSV being atomically committed. The JSON facade's return value can also be inspected directly in `MovieJsonService.search` or `details`.

## Where local data is stored

The standalone demo defaults to `~/.trigger-warning/demo` under the current OS account's home directory. It contains `users.csv` and `trigger_preferences.csv`. `TRIGGER_DEMO_DATA_DIR` overrides that directory. Generated demo accounts are retained so that the files can be inspected after a run.

The normal application preserves its existing `new FileUserDataAccessObject("users.csv", userFactory)` setup. Its account file is `users.csv` relative to the IntelliJ run configuration's **Working directory**, with `trigger_preferences.csv` and `saved_movies.csv` in the same directory. Use the account DAO's `getAccountPath()` and `getPreferencePath()`, and the saved-movie DAO's `getSavedMoviesPath()`, to print the actual locations. There is no SQLite engine or remote database in this feature: the requested local persistence uses CSV tables.

| Table | Header |
| --- | --- |
| Accounts | `username,password,account_created,num_likes,num_movie_ratings` |
| Preferences | `username,trigger_id,trigger_name,severity_threshold,warning_response,selected` |

Legacy `username,password` files can be read and migrate to the extended header on the next account write. Credentials retain the existing plain-text password contract; the separate local warnings document explains this limitation. Preferences store the actual enum names `LOW/MEDIUM/HIGH` and `SHOW_WARNING/SKIP_CONTENT/MUTE_CONTENT`, together with the selected boolean. CSV quoting supports commas, quotes, Unicode, and multiline values.

Storage belongs to the filesystem location on the device and operating-system account running the application. Running this project on another laptop creates a separate local store. Different application usernames within one store occupy separate rows and do not receive each other's preferences. There is no automatic synchronization between devices or OS accounts. Share one DAO instance per location in one application process; multiple independently opened writers are not coordinated as a database server would be.

## Saving movies from the existing application

Run `app.Main`, log in, search for a movie, and select **View details**. The bottom-right **Save this movie** button changes to **Remove from saved** once the CSV write succeeds. Return to search and open **My Profile** to see the saved movie. Each saved card has **Remove** beneath **View details**; either removal route refreshes the same collection. New accounts start with an empty saved list rather than sample movies.

The application owns one `FileSavedMoviesDataAccessObject` shared by the details and profile flows. It writes `saved_movies.csv` next to `users.csv` on the first save. In the usual IntelliJ project working directory, that is `/Users/huimingwang/IdeaProjects/team-project/saved_movies.csv`. Rows are separated by username and survive application restarts; the current login session is still memory-only. This storage is local to the checkout on this device and does not synchronize between devices. The generated file is ignored by Git.

If the account CSV has been reset or an account is missing, its saved-movie rows are retained without preventing startup. They remain inaccessible until that account exists again, and edits by another account preserve those rows. Blank usernames and malformed movie records are still rejected. Loading the saved-movie table does not rewrite either CSV file.

Following the existing account/settings pattern, `SavedMoviesInteractor` implements an input boundary and calls persistence/output boundaries. `SavedMoviesController` serializes disk work outside Swing's event thread, captures the account when an action is submitted, and rejects actions if the session changes before execution. The presenter updates the existing metadata and profile view models without navigating. Views contain no CSV or HTTP code. Saving uses the immutable `Movie` already loaded by the API, with no additional API request. The CSV stores card metadata; opening **View details** still retrieves fresh API details and reports by movie ID.

For another UI, inject `use_case.saved_movies.SavedMoviesInputBoundary` and call `load(movieId)`, `save(movie)`, or `remove(movieId)`. Success output contains `username`, `movieId`, `saved`, and the saved-movie list. An embeddable metadata panel can opt in through `setSavedMoviesController(controller, viewModel)`; the original constructor remains usable independently. `MovieCardPanel` also keeps its original constructor, with an optional third removal callback for saved cards.

New tests are in `src/test/java/use_case/saved_movies`, `src/test/java/interface_adapter/saved_movies`, `src/test/java/data_access/account/FileSavedMoviesDataAccessObjectTest.java`, `src/test/java/data_access/profile/SavedMoviesProfileIntegrationTest.java`, and `src/test/java/view/SavedMoviesViewIntegrationTest.java`. `src/test/java/app/AppBuilderApiIntegrationTest.java` exercises the normal login/search/details/profile composition, disk reload, account isolation, and both removal routes. Its existing opt-in live API test also saves a real API result to temporary CSV storage. Run `mvn clean verify spotless:check`, or set `DDD_LIVE_TEST=true` to include the live checks. All automated writes use temporary storage.

## Preference output for teammate settings use cases

Depend on `use_case.account.TriggerPreferencesDataAccessInterface`, implemented by the same CSV DAO as the account ports. It supplies `getPreferences`, `savePreferences` (complete replacement, empty clears), `addPreference` (insert/update by category ID), and `removePreference`. Use `TriggerPreference` with the existing enums; call `selected()` when enabling it and `deselect()` when disabling it. `getPreferences` and `get(username)` return defensive snapshots.

Save the account first through the existing signup/account port. Use the preference port for preference edits: mutating a returned profile or calling `save(User)` is not the preference persistence command. `save(User)` persists credentials/profile statistics and retains saved selections. `changePassword(User)` retains the original account creation time, statistics, and preferences. The session username is memory-only and starts logged out when a DAO is reopened.

See [design and SOLID reasoning](DESIGN.md), [test coverage and commands](TESTING.md), and [file contributions](FILES.md). Editable and rendered UML diagrams are in [uml](uml/README.md).
