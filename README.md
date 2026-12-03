# Trigger Warning
The readme should include information such as:
- information about the API(s) that your project uses 
- screenshots or animations demonstrating current functionality

## Team Information
### Team Members
- Sarina
- Seph
- Wenxiao
- Catherine
- Emirhan
- Toby
---
## Project Description
### Domain
- Trigger Warning is an app that provides users with warnings of when a potential trigger may happen in a piece of media, for example a movie or a book. It allows users to input triggers they have encountered, read others' warnings, and upload a book or movie transcript and read/watch it with in-built skips for their chosen triggers.
---
## User Stories
### _Sarina_
- Main Focus: Personalized Trigger Profile ~ As a user, I want to set up my personal trigger account profile so that the content I watch and/or read reflects my audio/visual preferences.
  - As a user, I want to view the list of triggers that are currently available by category so that I can select which triggers I want to filter out.
  - As a user, I want to set severity thresholds for each of my selected trigger so that the app can suggest relevant content that meets my chosen level of sensitivity.
  - As a user, I want to select how the app should respond to each trigger warning so that when a trigger occurs it is handled appropriately. 
  - As a user, I want to be able to make changes to my trigger profile so that the media I watch/read aligns with my current mood and preferences.
### _Seph_
- As a user, I want to narrow down my search results (e.g., by genre or release year) so that I can quickly find the exact movie I am looking for.
- As a user, I want to be informed when no movies match my search so that I know to try a different title.
- As a user, I want to see an overview of my profile, including my trigger preferences, thresholds, reviews, and saved movies, so that I can review my settings and activity in one place.
- As a user, I want to hide search results that contain triggers above my chosen thresholds so that I only see movies I am comfortable watching.
### _Wenxiao_
- As a user, I want to submit a trigger warning for a selected piece of media so that I can help other users know when potentially difficult content occurs.
- As a user, I want to create a community trigger category when none of the existing categories accurately describe the content I want to report, so that I can submit a more accurate trigger warning.
### _Catherine_
- As a user, I want to see a single consolidated warning for each trigger event so that I can understand what happens without having to read multiple reports of the same event.
- As a user, I want to see a confidence score for each trigger warning so that I can judge how reliable the warning is.
- As a user, I want to submit feedback on the accuracy of a trigger warning so that I can help improve the reliability of warnings for other users.
### _Emirhan_
- As a user, I want to upload subtitle files for my movies so that the app can find the trigger warnings I selected.
- As a user, I want to be able to see when each trigger warning start and end, so that i can skip or prepare myself.
- As a user, I want to be able to see a confidence score for thr trigger warnings, to see how reliable each of them is.
- As a user, I want to select which trigger warning that I want to accept or reject.
### _Toby_
- As a user, I want to choose from a spectrum of existing trigger warnings to create personalized content safety
- As a user, I want to conveniently access my preferences in triggers selection
- As a user, I want the warnings shown for a selected movie or book to reflect my saved trigger preferences.

------
## Use Cases
Use cases are grouped by team member, following the numbering in the app sketch legend: 

(1) Sarina (2) Seph (3) Toby (4) Catherine (5) Emirhan (6) Wenxiao

## 1) Sarina — My Account & Edit Profile Settings

### Use Case 1: Create Account 
**Primary actor:** User creating a personalized trigger profile for the first time.

**Preconditions:**
- The user is logged in for the first time given they do not have an existing account already created.
- The profile settings from trigger categories, thresholds, and response options are configured.

**Trigger:** The user clicks on register/create a Trigger profile account.

**Success outcome:** The user's personalized profile is created and saved (i.e. username, password, selected triggers, preferred trigger warning response and thresholds)

**Main success scenario:** 
1. The user able to create a unique username and password. 
2. The system presents the available trigger warnings, responses, and threshold adjustments. 
3. The user can select and filter out triggers to their preference, assigning thresholds to each selected trigger.
4. The system retains/saves the user's preferences. 
5. The system displays the user's profile settings.

**Extensions:**
- **3a.** User does not select any adjustments to their trigger warning preferences.
  1. The system informs user to fill out each section of the trigger profile.
- **5a.** User decides not to make an account and deletes unsaved profile.
  1. The system does not save the profile. It deletes the profile content.
  2. The use case ends.

### Use Case 2: Login to an Account
**Primary actor:** User with an existing account

**Preconditions:**
- The user already has an account.
- The user is not logged in.

**Trigger:** The user enters their username and password on the "My Account" page and selects Sign In.

**Success outcome:** The user is logged into their account and the home page is displayed.

**Main success scenario:**
1. The user opens the "My Account" page.
2. The user enters their username and password.
3. The user selects Sign In.
4. The system verifies the username and password.
5. The system logs the user in and displays the home page.

**Extensions:**
- **1a.** The user does not have an account.
  1. The user chooses to register.
  2. The system starts the User Creates/Signs Up for an Account use case (Use Case 1).
- **3a.** The username or password field is empty.
  1. The system prompts the user to fill in both fields.
  2. The user completes the fields and selects Sign In again.
- **4a.** The username or password is incorrect.
  1. The system informs the user that the login information is incorrect.
  2. The user may try again.

### Use Case 3: Edit Trigger Profile Settings
**Primary actor:** User wants to edit his/her/their trigger profile.

**Preconditions:**
- The user is logged into their account.
- User has looked through their profile settings and selected to edit that section of their profile.
- The system has a list of available/viewable trigger categories and their associated settings (i.e. severity threshold and warning response for each trigger).

**Trigger:** The user has navigated through the trigger profile and selected to make edits to his/her/their trigger preferences.

**Success outcome:** The system is able to display the updated trigger profile.

**Main success scenario:**
1. The user navigates to the trigger profile settings page. 
2. The system retrieves and displays the available trigger categories and identifies the triggers currently selected in the user's profile. 
3. The user selects or deselects triggers according to their preferences. 
4. The user selects an individual trigger to configure its settings. 
5. The system retrieves and displays the previously saved severity threshold and warning response for the selected trigger. 
6. The user adjusts the severity threshold by dragging or selecting their preferred severity level. 
7. The user selects or modifies the preferred warning response for the selected trigger. 
8. The user repeats steps 4–7 for any other selected triggers they wish to configure. 
9. The user saves their changes. 
10. The system validates the selections and saves the updated trigger categories, severity thresholds, and warning response preferences to the user's profile.

**Extensions:**
- **3a.** User has no changes they want to make or undo their changes.
  1. The system retains previous profile settings, disregarding unsaved changes.
  2. The use case ends with the existing profile remaining unchanged.
- **6a.** User did not configure the severity threshold of the trigger.
  1. The system prompts user to select severity threshold. 
  2. User adjusts the threshold or cancels the changes entirely. 
- **7a.** User did not select a warning response to the trigger.
  1. The system prompts user to choose one of the warning responses.
  2. User chooses a warning response for that trigger or cancels the changes entirely.
- **10a.** The system could not save any changes.
  1. The system informs the user that the change could not be saved. (Ex. This could be due to connection issue.)
  2. The system retains previously saved settings.
  3. The user can try again.

## 2) Seph — Home Page Search & Profile Overview

### Use Case 4: Search for a Movie

**Primary actor:** User searching for a specific movie

**Preconditions:**
- The user is on the home page.
- The movie database is available to the system.

**Trigger:** The user enters a movie title into the search bar and submits the search.

**Success outcome:** The system displays the movies matching the user's search, and the user can open the page of the movie they select.

**Main success scenario:**
1. The user enters a movie title into the search bar.
2. The user submits the search.
3. The system validates the search input.
4. The system retrieves the movies matching the title from the movie database.
5. The system displays the matching movies with their titles, posters, and release years.
6. The user selects a movie from the results.
7. The system starts the View Movie Details use case (Use Case 8) for the selected movie.

**Extensions:**
- **3a.** The search input is empty.
  1. The system prompts the user to enter a movie title.
  2. The user enters a title and resubmits the search.
- **4a.** The system cannot retrieve the results (e.g., due to a connection issue).
  1. The system informs the user that the search could not be completed.
  2. The user may retry or cancel.
- **4b.** No movies match the search.
  1. The system informs the user that no movies were found.
  2. The user may search with a different title.
  3. The use case ends.
- **5a.** The user chooses to filter the results.
  1. The system presents the available filter options (e.g., genre, release year).
  2. The user selects one or more filters.
  3. The system displays only the results that match the selected filters.
  4. If no results match, the system informs the user, who may change or clear the filters.

### Use Case 5: View Profile Overview

**Primary actor:** User viewing their profile

**Preconditions:**
- The user is logged into their account.

**Trigger:** The user selects the profile icon on the home page.

**Success outcome:** The system displays the user's profile overview, including their account information, saved trigger preferences and thresholds, submitted reviews, and saved movies.

**Main success scenario:**
1. The user selects the profile icon on the home page.
2. The system retrieves the user's account information, saved trigger preferences, thresholds, submitted reviews, and saved movies.
3. The system displays the profile overview.
4. The user reviews their profile information.

**Extensions:**
- **1a.** The user is not logged in.
  1. The system starts the Log In to an Account use case (Use Case 2).
  2. After the user logs in, the use case resumes at step 2.
- **2a.** The user has no saved trigger preferences, reviews, or saved movies.
  1. The system displays the corresponding section as empty with a short message.
  2. For trigger preferences, the system offers the option to configure them.
- **2b.** The system cannot retrieve the profile information.
  1. The system informs the user that the profile could not be loaded.
  2. The user may retry or cancel.
- **4a.** The user chooses to manage their preferences.
  1. The system displays the Edit Profile Settings page, where the user can update their trigger categories, thresholds, and warning responses (Use Cases 3–5).
- **4b.** The user selects a saved movie.
  1. The system starts the View Movie Details use case (Use Case 8) for that movie.
- **4c.** The user chooses to sign out.
  1. The system signs the user out and displays the "My Account" page.

## 3) Toby — Selected Movie Page & Movie Metadata

### Use Case 6: View Movie Details
_(Draft based on the "Selected Movie Page" and "Metadata" parts of the app sketch — Toby to confirm.)_

**Primary actor:** User viewing a selected movie

**Preconditions:**
- The user has selected a movie from the search results or from their saved movies.

**Trigger:** The user selects a movie.

**Success outcome:** The system displays the selected movie's details, along with its trigger warning timeline and the options to add a new trigger or see reviews.

**Main success scenario:**
1. The user selects a movie.
2. The system retrieves the movie's details from the movie database.
3. The system displays the movie's image, title, description, and additional metadata (e.g., release year, genre, runtime).
4. The system displays the movie's trigger warning timeline (Use Case 10) and the options to add a new trigger (Use Case 13) or see reviews (Use Case 11).

**Extensions:**
- **2a.** The system cannot retrieve the movie's details.
  1. The system informs the user that the movie could not be loaded.
  2. The user may retry or return to the previous page.
- **3a.** Some of the movie's details are unavailable.
  1. The system displays the available details and marks the missing ones as unavailable.

### Use Case 7: View Media Warnings Based on Saved Preferences

**Primary actor: User viewing personalized media warnings**

**Preconditions:**
- The user is logged into their account.
- The user has saved trigger preferences.
- The user has selected a movie or book.
  Trigger: The user chooses to view personalized trigger warnings for the selected media.

**Success outcome:** The system displays the available warnings that match the user’s saved trigger preferences.

**Main success scenario:**
1. The user requests personalized warnings for the selected media.
2. The system retrieves the user’s saved trigger preferences.
3. The system retrieves the selected media’s consolidated warnings.
4. The system matches the warnings against the selected trigger categories and any applicable severity thresholds.
5. The system displays matching warnings with their available locations, descriptions, and confidence scores.
6. The user selects a warning to inspect.
7. The system displays the selected warning’s details.

**Extensions:**
- 2a. The system cannot retrieve the user’s preferences.
  1. The system informs the user that their preferences could not be loaded.
  2. The user may retry or cancel.
- 3a. No warnings are available for the selected media.
  1. The system informs the user that no trigger warnings are currently available.
  2. The use case ends.
- 3b. The system cannot retrieve the media’s warnings.
  1. The system informs the user that the warnings could not be loaded.
  2. The user may retry or cancel.
- 4a. None of the available warnings match the saved preferences.
  1. The system informs the user that no available warnings match their preferences, without implying that the media is free of triggering content.
  2. The use case ends.

## 4) Catherine — Trigger Warning Timeline & Reviews

### Use Case 8: View and Review Consolidated Trigger Warnings

**Primary actor:** User viewing the selected media

**Preconditions:**
- The user has searched for and selected a piece of media.
- The selected media's page is loading.
- Trigger reports associated with the selected media are available in the system.

**Trigger:** The selected media's page begins loading.

**Success outcome:** The system returns and displays the latest consolidated trigger warnings, including their descriptions, timestamps, confidence scores, and contributing reports.

**Main success scenario:**
1. The system retrieves the available trigger reports and previously stored consolidated warnings for the selected media.
2. The system checks whether the stored consolidated warnings are up to date with the available reports.
3. If the stored warnings are outdated, the system consolidates the reports and recalculates the confidence scores.
4. The system saves the updated consolidated warnings and confidence scores.
5. The system returns the latest consolidated warnings and confidence scores.
6. The system displays the warnings in a timeline.
7. The user selects a warning to inspect it.
8. The system displays the individual reports contributing to the selected warning.

**Extensions:**
- **1a.** No trigger reports are available for the selected media.
  1. The system returns an empty collection of warnings.
  2. The system informs the user that no trigger warnings are currently available.
  3. The use case ends.

### Use Case 9: Submit Trigger Warning Feedback

**Primary actor:** User providing feedback

**Preconditions:**
- The user is viewing a consolidated trigger warning.
- The selected warning exists in the system.

**Trigger:** The user chooses to provide feedback on a consolidated trigger warning.

**Success outcome:** The user's feedback is recorded and associated with the selected consolidated trigger warning.

**Main success scenario:**
1. The user chooses to provide feedback on a trigger warning.
2. The system presents the available feedback options.
3. The user indicates whether the warning is accurate.
4. If the user indicates that the warning is inaccurate, the user may select a reason for their feedback.
5. The user submits their feedback.
6. The system records the feedback.
7. The system confirms that the feedback was submitted.

**Extensions:**
- **5a.** The system cannot record the feedback.
  1. The system informs the user that the feedback could not be submitted and that they may try again.
  2. The use case ends without recording the feedback.

## 5) Emirhan — Upload Your Own Media

### Use Case 10: Analyze Uploaded Subtitles

**Primary actor: User wanting to see the trigger warnings**

**Preconditions:**
- The user has a subtitle file (SRT) for the media
- The user has selected the categories of triggers they want in their profile


**Trigger:** The user uploads the subtitle file for analyze.

**Success outcome:** The system displays the potential triggers according to the user's selected triggers, 
with their categories, timestamps, confidence score, and the ability to accept or reject.

**Main success scenario:**
1. The user uploads an SRT subtitle file.
2. The system parses the file into timestamped caption segments.
3. The system retrieves the user's selected triggers.
4. The system checks each caption segment for the user's selected triggers.
5. The system displays the potential triggers in time order, marked as potential rather than guaranteed.
6. The user accepts or rejects each potential trigger.
7. The system keeps the accepted triggers as warnings for the media.


**Extensions:**
- **1a.** The file cannot be read.
  1. The system informs the user that the file could not be opened.
  2. The user can upload another file.
- **2a.** The file is not a valid SRT file (e.g., malformed timestamps).
  1. The system informs the user that the file format is invalid or not supported.
  2. The use case ends.
- **3a.** The user has not selected any triggers.
  1. The system checks for all available trigger categories instead.
- **4a.** No potential triggers are found.
  1. The system informs the user that no potential triggers were found.
  2. The use case ends.

## 6) Wenxiao — Submit a New Trigger & Review Form

### Use Case 11: Submit Trigger Warning

**Primary actor:** User submitting a trigger warning

**Preconditions:**

- The user has searched for and selected a piece of media.
- The selected media exists in the system.
- The system has a list of available trigger categories.

**Trigger:** The user chooses to submit a trigger warning for the selected media.

**Success outcome:** The user's trigger warning is successfully recorded and associated with the selected media, making it available for consolidation and display to other users.

**Main success scenario:**

1. The user selects the option to add a trigger warning for the selected media.
2. The system displays a trigger warning submission form.
3. The system displays the available trigger categories.
4. The user selects a trigger category.
5. The user enters the relevant information, including the start and end timestamps (when applicable), a description of the triggering content, and its severity level.
6. The user submits the trigger warning.
7. The system validates the submitted information.
8. The system saves the trigger warning and associates it with the selected media.
9. The system confirms that the trigger warning was successfully submitted.

**Extensions:**

- **4a.** No existing trigger category accurately describes the content.
  1. The user chooses to create a new community trigger category.
  2. The system initiates the Create Community Trigger Category use case (Use Case 14).
  3. After successfully creating the category, the user returns to the submission form and selects the new category.

- **7a.** The submitted information is incomplete or invalid.
  1. The system informs the user which information is missing or invalid.
  2. The user corrects the information and resubmits the form.

- **8a.** The system cannot save the trigger warning.
  1. The system informs the user that the submission was unsuccessful.
  2. The user may retry or cancel.
  3. If the user cancels, the use case ends without recording the warning.

### Use Case 12: Create Community Trigger Category

**Primary actor:** User creating a community trigger category

**Preconditions:**

- The user has access to the available trigger categories.
- The existing categories do not accurately describe the triggering content the user wants to report.

**Trigger:** The user chooses to create a new community trigger category.

**Success outcome:** A new community trigger category is successfully created and becomes available for selection when submitting trigger warnings.

**Main success scenario:**

1. The user selects the option to create a new trigger category.
2. The system displays a form for creating a community trigger category.
3. The user enters a category name and description.
4. The user submits the new category.
5. The system validates the submitted information.
6. The system checks whether a category with the same name already exists.
7. The system saves the new category as a community-created category.
8. The system confirms that the category was successfully created.
9. The new category becomes available for selection when submitting trigger warnings.

**Extensions:**

- **5a.** The category name or description is missing or invalid.
  1. The system informs the user of the missing or invalid information.
  2. The user corrects the information and resubmits the form.

- **6a.** A category with the same name already exists.
  1. The system informs the user that the category already exists.
  2. The user may select the existing category or enter a different name.

- **7a.** The system cannot save the new category.
  1. The system informs the user that the category could not be created.
  2. The user may retry or cancel.
  3. If the user cancels, the use case ends without creating the category.

### Use Case 13: Comment on a Trigger Warning
_(Draft based on the "Review Form" in the app sketch — Wenxiao to confirm.)_

**Primary actor:** User writing a comment about a trigger warning

**Preconditions:**
- The user is logged into their account.
- The user is viewing the reviews of a consolidated trigger warning.

**Trigger:** The user selects "Add Comment" for a trigger warning.

**Success outcome:** The user's comment is saved and displayed under the selected trigger warning.

**Main success scenario:**
1. The user selects "Add Comment" for a trigger warning.
2. The system displays the review form.
3. The user writes their comment.
4. The user submits the comment.
5. The system validates the comment.
6. The system saves the comment and associates it with the selected trigger warning.
7. The system displays the comment under the trigger warning.

**Extensions:**
- **5a.** The comment is empty or too long.
  1. The system informs the user what needs to be fixed.
  2. The user edits the comment and resubmits it.
- **6a.** The system cannot save the comment.
  1. The system informs the user that the comment could not be submitted.
  2. The system keeps the written comment so the user can retry or cancel.

---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case |
|-------------|--------------|
| Sarina | Create Account |
| Sarina | Login to an Account |
| Sarina | Edit Trigger Profile Settings |
| Seph | Search for a Movie |
| Seph | View Profile Overview |
| Toby | Save Trigger Preferences |
| Toby | Browse Trigger Preferences |
| Catherine | View and Review Consolidated Trigger Warnings |
| Catherine | Submit Trigger Warning Feedback |
| Emirhan | Analyze Uploaded Subtitles |
| Wenxiao | Submit a New Trigger|
| Wenxiao | Review Form |
---
## Entities
### Entity 1
### Entity 2
(Add additional entities as needed.)
---
## API Usage
**API Name:**
**Documentation:** [Link]
**How it is used in the program:**
---
## Design Diagrams
### UML Class Diagram
### Sequence Diagrams
---
## How to Run
[Instructions for running the program.]

---
## Notes
Link to Slides: https://docs.google.com/presentation/d/17c_46VmWSpbKd_MX34flg0v0Y5wzYPyVLOiRjhtNk8g/edit?usp=sharing

Link to Figma: https://www.figma.com/design/lfOflhqLBI4IXYdahOSp75/CSC207?node-id=0-1&t=gU9uKzAxIxzfKBMN-1

[Any additional project information.]


## Movie API integration on twang

Run `app.Main` for the existing login, signup, guest Explore, profile, logout, and settings
flows together with live movie search and selected details. `AppBuilder.addSearchMovieUseCase()`
installs the movie feature through its separate composition facade. Teammates can use
`MovieJsonOutput` for native-field JSON or embed `MovieMetadataPanel` for Swing details.

Application users need no API key file, IntelliJ settings, or dependency downloads. The maintainer
builds once with `mvn clean verify`, then distributes `target/TeamProject-1.0-SNAPSHOT.jar`.
Recipients with Java 11 or newer run `java -jar TeamProject-1.0-SNAPSHOT.jar`. This opens the
existing Swing application; internet access is required for live movie searches.

Source checkouts and packaged applications use the Supabase movie proxy configured in
`src/main/resources/movie-supabase.properties`. That file contains public connection settings;
the provider key stays in the server's Edge secret. Recipients receive one application file
and do not create or download configuration files.

The legacy direct development path is available only without Supabase settings. Its optional
maintainer overrides are `DDD_API_KEY` in the environment, the JVM property
`ddd.api.key`, `src/main/resources/movie-api.properties` under the working directory, then
`~/.trigger-warning/api.properties`. When none provides a key, the bundled resource is used.
Blank file keys fall through. Direct builds may bundle a provider key, which recipients could
extract; the configured Supabase build excludes that resource. No webpage is implemented here.

`PackagedMovieApplicationIntegrationTest` checks the distribution after packaging. Set `DDD_LIVE_TEST=true`
when running `mvn verify` to include live API checks from an isolated recipient environment.

Run `mvn clean verify spotless:check` for
project-wide Checkstyle, the tests, and scoped movie formatting. Protected main code
retains its existing formatting through an explicit Checkstyle legacy baseline.

## Supabase movie backend

This integration is limited to movie search/details and a saved-movie persistence adapter. Existing
account login, passwords, trigger preferences, and teammates' Swing layouts keep their current
implementations. The default saved-movie store remains CSV until the account team supplies a real
Supabase session. No local account or preference data is uploaded automatically.

The deployment sources are `supabase/functions/movie-api/` and
`supabase/migrations/20261203001301_movie_backend.sql`. The migration creates only
`movie_saved_items`, owner policies, and a private movie-proxy quota counter. The original deployment
and committed public settings still select `hzkgqsgrrcqqrbwzbuil`. The requested replacement is
`grjgaxbhxhbtgburzosu`; its deployment and connection switch are pending authorized project access
or deployment by its owner and receipt of its default public publishable key. The source now reads
the lowercase Edge secret `dtdd`; the older deployment has not been changed. Apply the migration
before deploying the new function. The function accepts the project's default publishable key
and allowlists search, details, and ratings.
It never accepts an arbitrary upstream URL or returns the provider key. Guest movie searching
remains available; private saved rows require an authenticated user token and owner RLS.

The proxy reserves a project-wide request budget transactionally before calling the provider.
Defaults are 30 upstream requests per minute and 5,000 per month; the maintainer can set
`MOVIE_PROXY_MINUTE_LIMIT` and `MOVIE_PROXY_MONTH_LIMIT` in Edge secrets for the subscribed tier.
Quota-service failure stops the upstream request. Provider failures use sanitized error codes and
numeric Retry-After; failed community reports remain explicitly unavailable in the Java output.

The committed `src/main/resources/movie-supabase.properties` selects the original project until
the replacement is ready. `movie-supabase.properties.example` has the replacement URL; supply its
default publishable key after deployment, then replace the active settings together. A public key
alone cannot install database objects or deploy a function. Never place `dtdd`,
a Supabase secret key, or a service-role key in that file. Runtime overrides are `SUPABASE_URL`,
`SUPABASE_PUBLISHABLE_KEY`, and `SUPABASE_MOVIE_FUNCTION`; JVM equivalents are
`movie.supabase.url`, `movie.supabase.key`, and `movie.supabase.function`.

`MovieApiFactory.fromConfiguration()` selects the proxy whenever those public settings are
configured. A proxy failure does not fall back to direct DTDD requests. Without Supabase settings,
the existing direct development setup above remains available. Supplying the actual public settings
file automatically activates the Maven `supabase` profile, which excludes `movie-api.properties`
from the distributable JAR, including stale compiler output. `mvn -Psupabase clean verify` also
selects that packaging profile explicitly; provide the public settings before distributing it.

For the account team's future login, `MovieSupabaseBackend.savedMovies(currentUsername, sessions)`
returns the existing `SavedMoviesDataAccessInterface`. `MovieSessionSource` supplies an immutable
snapshot of the app username, Supabase user UUID, bearer token, and expiry from that login result.
Missing, expired, or mismatched sessions fail before HTTP. Each request captures one owner/token
pair so Alice's pending request cannot be reassigned to Bob. No cloud accounts are fabricated.

An end user signs in through this application's login screen, never the Supabase dashboard.
The future account backend authenticates that app user and provides a token and the existing
`auth.users.id` to the movie session port behind the scenes. The current CSV-only login does not
create such a token; cloud saves therefore remain opt-in to the team's future login integration.
There is no extra ID field in the existing `User` class. Saved rows reference Supabase's existing
Auth UUID with `ON DELETE CASCADE`, and owner policies compare that UUID with `auth.uid()`.
Deleting the actual Auth user removes its movies; recreating the same username gets a different
UUID and cannot inherit them. Editing/resetting a local CSV does not delete a hosted Auth user.

For the local fallback, saved storage removes rows for accounts absent from the account port at
startup and before collection operations. Known live renames are migrated before orphan cleanup,
and normal restarts/password edits preserve the collection. Cleanup failures reject access instead
of silently retaining reclaimable rows. There is no account deletion API in the current login
code; external `users.csv` changes are loaded at the next restart. Deleting and recreating an
identical username entirely between app runs cannot be distinguished from the original CSV
account without a persistent identity or a deletion event; the cloud UUID addresses that limit.

Supply that port to the existing `MovieFeature.install(...)` saved-movie argument and the
`SavedMoviesProfileDataAccessObject` decorator when the team wires its login. Cloud calls belong on
a worker thread; the saved-movie controller already provides that dispatch. The account team can
choose its own profile-loading dispatch when it connects the cloud store. Metadata JSON remains
available through `MovieJsonOutput`, and the reusable movie panel remains `MovieMetadataPanel`.

Java tests under `src/test/java/data_access/supabase/`,
`src/test/java/data_access/account/SupabaseSavedMoviesDataAccessObjectTest.java`,
`src/test/java/interface_adapter/movie_api/MovieSessionSourceTest.java`, and
`src/test/java/app/MovieSupabaseBackendTest.java` exercise transport, proxy, session, and saved-row
contracts using local HTTP fixtures. No project account files or real credentials are used.

Backend tests use Node 24+, a development-only PostgreSQL/WASM engine, and the pinned Edge SDK:

```sh
npm --prefix supabase/tests ci --ignore-scripts
npm --prefix supabase/tests test
```

They execute the migration and owner policies in PostgreSQL, validate quota permissions and
constraints, and test Edge Function HTTP behavior and the actual SDK wrapper with synthetic
credentials. Hosted smoke checks also verify live search, details, reports, and anonymous denial
of saved-movie access. Owner CRUD is verified against local HTTP and PostgreSQL fixtures until
the account team supplies a real Supabase session; no hosted test accounts are created.
These tests do not prove hosted multi-instance concurrency.

For the replacement project's owner or an authorized teammate:

1. Review and apply `supabase/migrations/20261203001301_movie_backend.sql` once using your migration
   workflow. Check for existing movie objects first; do not reapply an already-applied migration
   or overwrite a teammate's table/function with the same name. No Auth settings need changing.
2. In that project's Edge Function Secrets, confirm the provider key is stored as `dtdd` (case
   sensitive). Keep it there; never send it through chat or commit it.
3. From this project directory, deploy only this function:

   ```sh
   supabase functions deploy movie-api --project-ref grjgaxbhxhbtgburzosu --no-verify-jwt
   ```

   The function itself validates the public publishable key. The gateway JWT check is disabled
   because a modern publishable key is not a JWT; the owner-only saved table still uses Auth/RLS.
4. Provide the replacement project's **default public publishable key** (`sb_publishable_...`),
   and confirm the migration/function deployment succeeded. Do not provide an admin key, a
   service-role key, a database password, or any Supabase dashboard login credentials.
5. Replace the active public settings with the new project URL and matching key together, then
   run `DDD_LIVE_TEST=true mvn clean verify spotless:check` to verify the configured API, panel,
   temporary local persistence, and credential-free packaged application against that deployment.
