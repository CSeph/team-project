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
- As a user, I want to submit a review on an individual user's trigger warning so that I can help make the single consolidated trigger warning for that event more accurate.
### _Catherine_
- As a user, I want to see a timeline of consolidated trigger warnings on a piece of media's page, with each triggering event shown only once so that I can understand when triggers occur without reading multiple duplicate warnings.
- As a user, I want to be able to look at the individual trigger warnings that make up a consolidated warning, so that I can judge how reliable it is and learn more detail about what others have said happens.
- As a user, I want to filter the timeline to the triggers and severity, starting from the preferences in my profile, so that I can focus on warnings that matter to me, or check other triggers as well.
### _Emirhan_
- As a user, I want to upload subtitle files for my movies so that the app can create the trigger warnings I need.
- As a user, I want to be able to see when each trigger warning start and end, so that I can skip or prepare myself.
- As a user, I want to be able to see a confidence score for the trigger warnings, to see how reliable each of them is.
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

## 4) Catherine — Trigger Warning Timeline

### Use Case 7: View Consolidated Trigger Timeline

**Primary actor:** User viewing the selected media

**Preconditions:**
- The user has selected a piece of media.

**Trigger:** The user opens the selected media's page.

**Success outcome:** The user sees one timeline of the media's consolidated warnings, filtered by default to their saved trigger preferences, showing each trigger event once with its category, when it occurs, and its severity. The media's consolidated warnings and confidence scores are stored and up to date, so they do not have to be recalculated on the next visit.

**Main success scenario:**
1. The user opens the page of the selected media.
2. The system retrieves the consolidated warnings stored for the media, whether they are marked as out of date, and the user's saved trigger preferences.
3. The system checks that the stored consolidated warnings are up to date.
4. The system filters the consolidated warnings to those in the categories the user selected whose severity meets the user's threshold for that category (the default filter).
5. The system displays the matching consolidated warnings in a timeline showing each one's category, when it occurs in the media, and its severity, together with the filter being applied.

**Extensions:**
- **2a.** The system cannot retrieve the stored consolidated warnings.
  1. The system tells the user that the warnings could not be loaded and that they may try again.
  2. The use case ends.
- **2b.** The user has no saved trigger preferences, or they cannot be loaded.
  1. The system applies no default filter, so the full timeline is shown.
- **3a.** The stored consolidated warnings are marked as out of date (trigger warnings or feedback have been added since they were last updated), or none are stored yet.
  1. The system retrieves the media's trigger warnings and their feedback.
  2. The system combines the trigger warnings that describe the same trigger event into one consolidated warning each.
  3. The system calculates the confidence score of each consolidated warning.
  4. The system saves the updated consolidated warnings and confidence scores and marks them as up to date.
  5. The use case continues at step 4.
- **3b.** The update cannot be completed (the system cannot retrieve the trigger warnings or cannot save the result).
  1. The use case continues at step 4 with the consolidated warnings the system has, and the system tells the user that the timeline may be out of date.
- **5a.** The user changes or clears the filter.
  1. The user selects the trigger categories and severity levels they want to see.
  2. The system shows the consolidated warnings that match the new selections.
- **5b.** There are no warnings to display (none have been submitted for the media, or none match the filter).
  1. The system tells the user that no trigger warnings were found, without implying that the media is free of triggering content.
  2. The user may change or clear the filter.

### Use Case 8: View Consolidated Trigger Warning Details

**Primary actor:** User viewing a consolidated trigger warning

**Preconditions:**
- The user is viewing the trigger timeline of a piece of media (Use Case 7).
- The timeline shows at least one consolidated warning.

**Trigger:** The user selects a consolidated warning on the timeline.

**Success outcome:** The user sees an expanded view of the consolidated warning, including its confidence score and each individual trigger warning that it combines.

**Main success scenario:**
1. The user selects a consolidated warning on the timeline.
2. The system retrieves the stored consolidated warning and its confidence score.
3. The system retrieves the individual trigger warnings that were combined into it, including who submitted each and when.
4. The system displays an expanded view with the consolidated warning's category, time range, severity, description, and confidence score, followed by its individual trigger warnings.
5. The user looks through the individual trigger warnings and may submit feedback on one (Use Case 11).

**Extensions:**
- **2a.** The system cannot retrieve the consolidated warning.
  1. The system tells the user that the details could not be loaded and that they may try again.
  2. The use case ends.
- **3a.** The system cannot retrieve the individual trigger warnings.
  1. The system displays the consolidated warning and its confidence score, and tells the user that the individual trigger warnings could not be loaded.
  2. The user may retry or return to the timeline.

## 5) Emirhan — Upload Your Own Media

### Use Case 9: Analyze Uploaded Subtitles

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

### Use Case 10: Submit Trigger Warning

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

- **4a.** No listed category fits the triggering content.
  1. The user selects `Other`.
  2. The user explains the trigger in the warning description and continues with the same submission form.

- **7a.** The submitted information is incomplete or invalid.
  1. The system informs the user which information is missing or invalid.
  2. The user corrects the information and resubmits the form.

- **8a.** The system cannot save the trigger warning.
  1. The system informs the user that the submission was unsuccessful.
  2. The user may retry or cancel.
  3. If the user cancels, the use case ends without recording the warning.

### Use Case 11: Submit Feedback on a Trigger Warning

**Primary actor:** 

**Preconditions:**

- 

**Trigger:** 

**Success outcome:** 

**Main success scenario:**

1. 

**Extensions:**

- **5a.** 
  1. 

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
| Catherine | View and Review Consolidated Trigger Warnings |
| Catherine | Submit Trigger Warning Feedback |
| Emirhan | Analyze Uploaded Subtitles |
| Wenxiao | Submit a New Trigger Warning|
| Wenxiao | Feedback Form |
---
## Entities
### Account
- **`User`**: Represents a registered user account, holding login credentials, an optional profile picture, and a `TriggerProfile`.
- **`UserFactory`**: Factory for creating `User` instances.

### Media & Warnings
- **`Media`**: Interface representing a piece of media (such as a movie or book) with an ID, title, description, and genres.
- **`Movie`**: Implements `Media`, storing movie metadata (title, release year, genres, rating, overview, poster) and associated warnings.
- **`MovieWarning`**: Represents a trigger warning report returned from DoesTheDogDie, including category, description, optional timestamps, and severity.
- **`TriggerLocation`**: Interface representing where a trigger occurs in a piece of media, with implementations for timed intervals (`TimeSpanLocation`), book pages (`PageSpanLocation`), or untimed/whole-media warnings (`UnspecifiedLocation`).
- **`TriggerWarning`**: Interface representing a trigger warning with a category, severity, `TriggerLocation`, and description.
- **`TriggerWarningEntry`**: Implements `TriggerWarning` for an individual user- or API-submitted report, along with its author, source, and attached `WarningReview` feedback.
- **`WarningReview`**: Stores user feedback on a `TriggerWarningEntry` (start/end timing feedback and description/severity accuracy).
- **`ConsolidatedTriggerWarning`**: Implements `TriggerWarning` for an algorithm-generated warning combining one or more `TriggerWarningEntry` reports with a confidence score.
- **`MediaTimelineState`**: Holds a media item's cached `ConsolidatedTriggerWarning` list and an `outOfDate` flag indicating whether consolidation needs to be re-run.

### Trigger Profile & Subtitle Analysis
- **`TriggerProfile`**: Stores a user's saved trigger preferences and account activity counts.
- **`TriggerPreference`**: Pairs a `TriggerCategory` with a user's `SeverityThreshold` and `WarningResponse`.
- **`TriggerCategory`**: Identifies a trigger category by its internal name and display label.
- **`SeverityThreshold`**: Enum defining sensitivity levels (`LOW`, `MEDIUM`, `HIGH`).
- **`WarningResponse`**: Enum defining how a trigger is handled (`SHOW_WARNING`, `SKIP_CONTENT`, `MUTE_CONTENT`).
- **`CaptionSegment`**: Represents a single timed subtitle cue (start time, end time, and text).
- **`TriggerDetection`**: Represents a trigger detected inside a `CaptionSegment`, including category, matched term, and confidence score.

---
## Architecture
This project follows Clean Architecture with an MVP/ViewModel-driven Swing UI. See [ARCHITECTURE.md](ARCHITECTURE.md) for an overview of the layer boundaries, package layout, composition root, and how to trace a feature end-to-end.

---
## API Usage

### Movie API integration on twang
**API Name:** DoesTheDogDie API
**Documentation:** https://www.doesthedogdie.com/api/3.0
**How it is used in the program:**

Run `app.Main` for the existing login, signup, guest Explore, profile, logout, and settings
flows together with live movie search and selected details. `AppBuilder.addSearchMovieUseCase()`
installs the movie feature through its separate composition facade. Teammates can use
`MovieJsonOutput` for native-field JSON or embed `MovieMetadataPanel` for Swing details.

Application users need no API key file, IntelliJ settings, or dependency downloads. The maintainer
builds once with `mvn clean verify`, then distributes `target/TeamProject-1.0-SNAPSHOT.jar`.
Recipients with Java 11 or newer run `java -jar TeamProject-1.0-SNAPSHOT.jar`. This opens the
existing Swing application; internet access is required for live movie searches.

For a source checkout, the maintainer copies `src/main/resources/movie-api.properties.example`
to `src/main/resources/movie-api.properties` and supplies the existing team key before building.
Git ignores the real file, while Maven includes it and the runtime libraries inside the JAR.
Recipients receive this single application file and do not create or download configuration files.
Recipients can inspect the JAR and extract its bundled key.

Optional maintainer overrides remain available: `DDD_API_KEY` in the environment, the JVM property
`ddd.api.key`, `src/main/resources/movie-api.properties` under the working directory, then
`~/.trigger-warning/api.properties`. When none provides a key, the bundled resource is used.
Blank file keys fall through. For a future hosted webpage, configure the key once on the server
and keep API requests there; visitors would not need a key or local configuration. No web hosting
or webpage is implemented here.

`PackagedMovieApplicationIntegrationTest` checks the distribution after packaging. Set `DDD_LIVE_TEST=true`
when running `mvn verify` to include live API checks from an isolated recipient environment.

Run `mvn clean verify spotless:check` for
project-wide Checkstyle, the tests, and scoped movie formatting. Protected main code
retains its existing formatting through an explicit Checkstyle legacy baseline.

### Supabase

### Movie API
**API Name:** DoesTheDogDie API
**Documentation:** https://www.doesthedogdie.com/api/3.0
**How it is used in the program:**


Run `app.Main` for the existing login, signup, guest Explore, profile, logout, and settings
flows together with live movie search and selected details. `AppBuilder.addSearchMovieUseCase()`
installs the movie feature through its separate composition facade. Teammates can use
`MovieJsonOutput` for native-field JSON or embed `MovieMetadataPanel` for Swing details.

Application users need no API key file, IntelliJ settings, or dependency downloads. The maintainer
builds once with `mvn clean verify`, then distributes `target/TeamProject-1.0-SNAPSHOT.jar`.
Recipients with Java 11 or newer run `java -jar TeamProject-1.0-SNAPSHOT.jar`. This opens the
existing Swing application; internet access is required for live movie searches.

For a source checkout, the maintainer copies `src/main/resources/movie-api.properties.example`
to `src/main/resources/movie-api.properties` and supplies the existing team key before building.
Git ignores the real file, while Maven includes it and the runtime libraries inside the JAR.
Recipients receive this single application file and do not create or download configuration files.
Recipients can inspect the JAR and extract its bundled key.

Optional maintainer overrides remain available: `DDD_API_KEY` in the environment, the JVM property
`ddd.api.key`, `src/main/resources/movie-api.properties` under the working directory, then
`~/.trigger-warning/api.properties`. When none provides a key, the bundled resource is used.
Blank file keys fall through. For a future hosted webpage, configure the key once on the server
and keep API requests there; visitors would not need a key or local configuration. No web hosting
or webpage is implemented here.

`PackagedMovieApplicationIntegrationTest` checks the distribution after packaging. Set `DDD_LIVE_TEST=true`
when running `mvn verify` to include live API checks from an isolated recipient environment.

Run `mvn clean verify spotless:check` for
project-wide Checkstyle, the tests, and scoped movie formatting. Protected main code
retains its existing formatting through an explicit Checkstyle legacy baseline.

### Database API
**API Name:** Supabase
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
