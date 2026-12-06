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
- As a user, I want to select Other and describe the content when the existing categories do not fit, so that I can still report the trigger warning.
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
- As a user, I want to view the details about the media presented to me so I can know if it fits my preferences
- As a user, I want to be able to quickly navigate to media that I previously found interesting
- As a user, I want to save a selected movie from its details page so I can find it again in my profile.
- As a user, I want to remove a saved movie from my profile so that Saved Movies contains only the movies I want to keep.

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
7. The system starts the View Movie Details use case (Use Case 6) for the selected movie.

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
  1. The system displays the Edit Profile Settings page, where the user can update their trigger categories, thresholds, and warning responses (Use Case 3).
- **4b.** The user selects a saved movie.
  1. The system starts the View Movie Details use case (Use Case 6) for that movie.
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
4. The system displays the movie's trigger warning timeline (Use Case 9) and the options to add a new trigger (Use Case 12) or comment on a warning (Use Case 14).

**Extensions:**
- **2a.** The system cannot retrieve the movie's details.
  1. The system informs the user that the movie could not be loaded.
  2. The user may retry or return to the previous page.
- **3a.** Some of the movie's details are unavailable.
  1. The system displays the available details and marks the missing ones as unavailable.

### Use Case 7: Add Movie to Saved Movies

**Primary actor:** User saving a selected movie

**Preconditions:**
- The user is logged into their account.
- The user is viewing a selected movie's details (Use Case 6).
- The saved-movie backend is connected to an authenticated session for that account.

**Trigger:** The user selects "Save this movie" on the movie details page.

**Success outcome:** The selected movie is saved once under the user's account and appears in Saved Movies on their profile.

**Main success scenario:**
1. The user selects "Save this movie".
2. The system identifies the selected movie and the account that requested the save.
3. The system adds the movie to that account's saved collection.
4. The system confirms the save and changes the details-page action to "Remove from saved".
5. The user opens their profile (Use Case 5).
6. The system displays the saved movie with "View Details" and "Remove" actions.

**Extensions:**
- **2a.** The selected movie is missing or invalid.
  1. The system informs the user that a valid movie must be selected and does not save an entry.
  2. The user may return to the search results and select another movie.
- **2b.** The user signs out or switches accounts before the save is sent.
  1. The system cancels the request without saving the movie to another account.
- **3a.** The movie is already saved.
  1. The system keeps the existing entry without creating a duplicate and displays "Remove from saved".
- **3b.** Storage is unavailable or the save fails.
  1. The system informs the user that the movie could not be saved and does not display a successful save.
  2. The user may retry or cancel.

**Current integration status (Use Cases 7–8):** The account team's authenticated session for Supabase saved movies has not been connected yet. Until it is supplied, the Save/Remove actions display a not-connected message rather than claiming to update Supabase. The success scenarios describe the intended behavior after that connection.

### Use Case 8: Remove Saved Movie from Profile

**Primary actor:** User removing a saved movie

**Preconditions:**
- The user is logged into their account.
- The user is viewing their profile overview (Use Case 5), which displays a saved movie.
- The saved-movie backend is connected to an authenticated session for that account.

**Trigger:** The user selects "Remove" beneath "View Details" on a saved movie card.

**Success outcome:** The movie is removed from that user's saved collection and no longer appears in their profile's Saved Movies section.

**Main success scenario:**
1. The user selects "Remove" on a saved movie card.
2. The system identifies the movie and the account that requested the removal.
3. The system removes that movie from that account's saved collection.
4. The system confirms the removal and refreshes Saved Movies on the profile.
5. If the collection is now empty, the system displays the empty Saved Movies state.

**Extensions:**
- **1a.** The user selects "Remove from saved" on the movie details page instead.
  1. The system follows steps 2–3 and changes the details-page action to "Save this movie" after successful removal.
  2. The profile displays the updated collection when opened.
- **2a.** The user signs out or switches accounts before the removal is sent.
  1. The system cancels the request without removing a movie from another account.
- **3a.** The movie has already been removed or is no longer present.
  1. The system leaves the collection unchanged and refreshes the profile to show the current saved movies.
- **3b.** Storage is unavailable or the removal fails.
  1. The system informs the user that the movie could not be removed and does not display a successful removal.
  2. The user may retry or cancel.
- **3c.** The authenticated saved-movie connection has not been connected yet.
  1. The system displays the not-connected message described in Use Case 7 and does not claim to remove the movie from Supabase.

## 4) Catherine — Trigger Warning Timeline & Reviews

### Use Case 9: View and Review Consolidated Trigger Warnings

**Primary actor:** User viewing the selected media

**Preconditions:**
- The user has searched for and selected a piece of media.
- The selected media's page is loading.
- Trigger reports associated with the selected media are available in the system.

**Trigger:** The selected media's page begins loading.

**Success outcome:** The system returns and displays the latest consolidated trigger warnings, including their descriptions, timestamps, confidence scores, and contributing reports.

**Main success scenario:**
1. The system retrieves current user-submitted and Does the Dog Die reports for the selected media.
2. The system consolidates reports that describe the same trigger event and retains separate events for different categories.
3. For each timed warning, the system stores tightest, widest, and weighted-average location estimates together.
4. The system writes an optional per-user cache; cache failures do not prevent reports from appearing.
5. The system selects a location estimate using the user's sensitivity for each category: low uses tightest, high uses widest, and medium or unset uses weighted average.
6. The timeline checks the user's saved trigger types by default. A searchable checkbox menu supports multiple types, Select all, and Deselect all; a separate All triggers button shows every type.
7. Does the Dog Die reports appear as untimed warnings. Unmatched provider categories map to Other.
8. The timeline reports both the visible count and the unfiltered total across all sources and warning types.
9. A warning can be expanded when at least one user submitted a contributing report. Its details view lists every report used to build that consolidated warning.

The displayed confidence is the application's consolidation score. It combines the number of reports, how closely their reports agree, and attached user reviews. It is a heuristic score, not a probability supplied by Does the Dog Die.

**Extensions:**
- **1a.** No trigger reports are available for the selected media.
  1. The system returns an empty collection of warnings.
  2. The system informs the user that no trigger warnings are currently available.
  3. The use case ends.

### Use Case 10: Submit Trigger Warning Feedback

**Primary actor:** User providing feedback

**Preconditions:**
- The user opened a consolidated warning and can see one of its contributing user-submitted reports.
- The selected individual report exists in the system.

**Trigger:** The user chooses **Review this report** on an individual community report.

**Success outcome:** The user's feedback is recorded against the selected individual community report.

**Main success scenario:**
1. The user opens a consolidated warning from the movie timeline.
2. The system displays the contributing individual reports.
3. The user chooses to review one community report.
4. The system presents timing, description, and severity ratings for that report.
5. The user selects one or more ratings and submits them.
6. The system records the review against the individual report and marks affected timelines stale.
7. The system confirms that the review was submitted.

**Extensions:**
- **5a.** The system cannot record the feedback.
  1. The system informs the user that the feedback could not be submitted and that they may try again.
  2. The use case ends without recording the feedback.

## 5) Emirhan — Upload Your Own Media

### Use Case 11: Analyze Uploaded Subtitles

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

## 6) Wenxiao — Community Trigger Warnings

This section follows the Community numbering in the updated use-case draft. Catherine owns viewing consolidated warnings and reviewing their contributing individual reports. Opening a consolidated warning reveals its reports; review controls appear on user-submitted reports there. Consolidated warnings themselves cannot be reviewed. Reviews are separate from the UC15 text comment.

The shared Supabase database has tables for categories, warnings, comments, and individual warning reviews. The Supabase data access adapter uses the current app user's Supabase Auth access token. The movie page shows consolidated warnings separately from metadata. Individual community reports and their review controls appear only after opening a consolidated warning. UC15 has a separate comment interactor and storage support, with the comment screen pending.

### Use Case 12: Submit Trigger Warning

**Primary actor:** User submitting a trigger warning

**Preconditions:**

- The user is signed in through the app.
- The user has opened a movie’s details.
- The system has a list of available trigger categories.

**Trigger:** The user chooses to submit a trigger warning for the selected media.

**Success outcome:** The user's trigger warning is successfully recorded and associated with the selected media, so another signed-in user can find it on the same movie.

**Main success scenario:**

1. From the selected movie’s details, the user selects “Add Trigger Warning.”
2. The system displays a trigger warning submission form.
3. The system displays the available trigger categories.
4. The user selects a trigger category.
5. The user enters or selects the required start and end times in HH:mm:ss, adds a description, and chooses a severity level (Low, Medium, or High).
6. The user submits the trigger warning.
7. The system validates the submission, including that the start time is strictly earlier than the end time.
8. The system saves the trigger warning with the selected movie’s ID and the signed-in user as its author.
9. The system confirms that the trigger warning was successfully submitted.

**Extensions:**

- **4a.** No listed category fits the triggering content.
  1. The user selects Other.
  2. The user explains the trigger in the warning description and continues with the same submission form.
- **4a.** No existing trigger category accurately describes the content.
  1. The user chooses to create a new community trigger category.
  2. The system initiates the Create Community Trigger Category use case (Use Case 13).
  3. After successfully creating the category, the user returns to the submission form and selects the new category.

- **7a.** The submitted information is incomplete or invalid.
  1. The system informs the user which information is missing or invalid.
  2. The user corrects the information and resubmits the form.

- **8a.** The system cannot save the trigger warning.
  1. The system informs the user that the submission was unsuccessful.
  2. The user may retry or cancel.
  3. If the user cancels, the use case ends without recording the warning.

- **6a.** The user cancels before submitting.
  1. If a saved draft exists, the system asks whether to keep editing, keep the saved version, or delete it.
  2. If the user leaves the form, the system discards unsaved edits and returns to the warning list.

- **6b.** The user returns to movie details or closes the app with unsaved edits.
  1. The system offers to keep editing, save the draft, or discard it.
  2. If saved, the draft stays on this computer for the same account and movie, including after the application restarts.
  3. When the user opens the warning submission form again, the system offers to restore the saved draft or start fresh.

### Use Case 14: Comment on a Trigger Warning

**Primary actor:** User writing a comment about a trigger warning

**Preconditions:**
- The user is logged into their account.
- The user is viewing an existing trigger warning.

**Trigger:** The user selects "Add Comment" for a trigger warning.

**Success outcome:** The user's comment is saved and displayed under the selected trigger warning.

**Main success scenario:**
1. From the selected warning, the user chooses to add a text comment.
2. The system displays the comment form.
3. The user writes their comment.
4. The user submits the comment.
5. The system checks that the comment contains text and has at most 1,000 characters.
6. The system saves the comment with the selected warning’s ID and the signed-in user as its author.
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
| Toby | View Movie Details |
| Toby | Add Movie to Saved Movies |
| Toby | Remove Saved Movie from Profile |
| Catherine | View and Review Consolidated Trigger Warnings |
| Catherine | Submit Trigger Warning Feedback |
| Emirhan | Analyze Uploaded Subtitles |
| Wenxiao | Submit Trigger Warning |
| Wenxiao | Comment on a Trigger Warning |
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

Open `pom.xml` as a Maven project in IntelliJ and select a Java SDK version 11 or newer.
Select **Main (Supabase)** from the run configuration dropdown and click Run. The shared
configuration is `.run/Main_Supabase.run.xml`; it uses the bundled public project settings.
Build the production classes first using the package command below. The run configuration skips
IntelliJ's automatic Make step because it compiles the unrelated legacy account/profile tests,
which currently use outdated interfaces.

Running `app.Main` directly also works without manually entering environment variables:
`SupabaseConfig` loads the existing `movie-supabase.properties` resource. Deployment overrides
remain available through `SUPABASE_URL` and `SUPABASE_KEY` (or `SUPABASE_PUBLISHABLE_KEY`).
Users need an account in this application for private account features; they do not need a
Supabase dashboard account, an IntelliJ database connection, or the provider's private API key.

To inspect hosted records, open the project's **Table Editor** and choose `profiles` or
`trigger_preferences`; Auth accounts are under **Authentication → Users**. On this branch, new
saved movies use `movie_saved_items`, and submitted warnings use `community_trigger_warnings`.
Existing CSV/TSV files remain untouched and are not automatically imported. Warning drafts stay local;
community warning comments remain separate from individual report reviews.

The trigger timeline cache is scoped to the signed-in owner in `media_timelines` and
`consolidated_warnings`. Each consolidated row stores tightest, widest, and weighted-average location
objects. The viewer chooses one from that user's category sensitivity without replacing the other
two estimates. A low sensitivity uses the tightest estimate, high uses the widest, and medium or
unset uses the weighted average. A missing, stale, or incomplete set of estimates is rebuilt from
current reports and all three estimates are saved together for that user.

The timeline's **Time bounds** filter applies one choice to all timed warnings: **My profile**,
**Tightest**, **Average**, or **Widest**. Untimed warnings remain in their separate, hideable section.
The searchable **Trigger warning types** menu starts with the types saved in the user's profile and
supports multiple selections with **Select all** and **Deselect all** controls. The adjacent **All
triggers** button selects every type. **Clear filters** restores the profile's saved types, clears
the severity threshold, and returns time bounds to **My profile**. An empty type selection shows no
warnings. Changing filters keeps the movie page at its current scroll position.

Timed consolidated warnings appear in a chronological timeline with a fixed-width time column;
untimed consolidated warnings are listed underneath. Provider-only warnings do not offer a details
action. Once a warning with user submissions is expanded, its details view lists every contributing
report. Only user-submitted reports have a review button, and it appears on the individual report
inside the details view. Apply `supabase/migrations/20261205140000_community_warning_reviews.sql` after the
timeline cache migration to enable review storage. Apply
`supabase/migrations/20261205150000_community_report_timeline_invalidation.sql` as well so every
account's cached timeline is refreshed when a shared report is added or edited. Profile settings,
the report form, and timeline filters load category names and display labels from
`community_trigger_categories`; populate that table with the shared category list before use.

The standard `mvn package` lifecycle currently compiles legacy account/profile tests that do not
match the current account interfaces. To package the runnable app while those tests are being
updated, use `mvn -Dcheckstyle.skip=true -Dmaven.test.skip=true package`, then run
`java -jar target/TeamProject-1.0-SNAPSHOT.jar` on a computer with a graphical desktop.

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

The default application connects movie search/details, Saved Movies, and community warning
submissions to the existing Supabase project. Account/password/preference implementations and
teammates' Swing layouts are retained. Save/Remove uses the existing cloud saved-movie adapter;
community warning forms use the existing cloud community adapter. Rejected writes use existing
failure views. A confirmed warning whose list refresh fails reports that it was submitted and
asks the user to reopen the page rather than suggesting that the write failed.

New records appear in `movie_saved_items` and `community_trigger_warnings`. Local `saved_movies.csv`
and `~/.trigger-warnings/community.tsv` files are preserved without automatic upload. Warning
JSON drafts remain under `~/.trigger-warnings/drafts/`. Comment submission is outside this change.

The deployment sources are `supabase/functions/movie-api/` and
`supabase/migrations/20261203011900_movie_backend.sql`. That migration creates only
`movie_saved_items`, owner policies, and a private movie-proxy quota counter. The timeline cache
schema is in `supabase/migrations/20261205130000_trigger_timeline_cache.sql`. The movie migration and
`movie-api` function are deployed to `grjgaxbhxhbtgburzosu`, which this checkout now targets.
The former project `hzkgqsgrrcqqrbwzbuil` retains its separate deployment and migration history.
The function reads the lowercase Edge secret `dtdd`, accepts the project's default publishable
key, and allowlists search, details, and ratings. The secret name and function name are separate.
It never accepts an arbitrary upstream URL or returns the provider key. Guest movie searching
remains available; private saved rows require an authenticated user token and owner RLS.

The proxy reserves a project-wide request budget transactionally before calling the provider.
Defaults are 30 upstream requests per minute and 5,000 per month; the maintainer can set
`MOVIE_PROXY_MINUTE_LIMIT` and `MOVIE_PROXY_MONTH_LIMIT` in Edge secrets for the subscribed tier.
Quota-service failure stops the upstream request. Provider failures use sanitized error codes and
numeric Retry-After; failed community reports remain explicitly unavailable in the Java output.

The committed `src/main/resources/movie-supabase.properties` selects the deployed project
automatically. `movie-supabase.properties.example` provides its public-settings template. When
changing projects, replace the URL and matching default publishable key together after deployment.
A public key alone cannot install database objects or deploy a function. Never place `dtdd`,
a Supabase secret key, or a service-role key in that file. Runtime overrides are `SUPABASE_URL`,
`SUPABASE_PUBLISHABLE_KEY`, and `SUPABASE_MOVIE_FUNCTION`; JVM equivalents are
`movie.supabase.url`, `movie.supabase.key`, and `movie.supabase.function`.

`MovieApiFactory.fromConfiguration()` selects the proxy whenever those public settings are
configured. A proxy failure does not fall back to direct DTDD requests. Without Supabase settings,
the existing direct development setup above remains available. Supplying the actual public settings
file automatically activates the Maven `supabase` profile, which excludes `movie-api.properties`
from the distributable JAR, including stale compiler output. `mvn -Psupabase clean verify` also
selects that packaging profile explicitly; provide the public settings before distributing it.

`AppBuilder` adapts the existing Supabase login session to `MovieSessionSource` and shares the
cloud saved-movie port with movie details and the profile decorator. The snapshot contains the
username, Auth UUID, bearer token, and actual expiration from `expires_at` or `expires_in`.
Missing, expired, or mismatched sessions fail before saved-movie HTTP requests. No token lifetime
is invented for older sessions; users with expired credentials must sign in again.

Each community screen captures the signed-in Auth UUID as its author. Its token callback rejects
sign-out, account changes, and expiry, so an old screen cannot submit using another account's
token. Existing category and warning lists come from Supabase. Logout clears the cloud session
as well as the existing local session, even if remote session revocation is unavailable.

Saved rows reference `auth.users.id` with `ON DELETE CASCADE`, and owner policies compare that
UUID with `auth.uid()`. Deleting an Auth user removes its saved movies; a replacement account
cannot inherit them by reusing a username. Editing a local CSV does not delete a hosted account.

`AppBuilder.withSavedMovies(store)` remains available for an alternate persistence port supplied
before installing movie/profile use cases. The default already selects Supabase. Native metadata
JSON remains available through `MovieJsonOutput`, and `MovieMetadataPanel` remains embeddable.

In connected mode, a provider's missing-movie exception prepares the saved-movie failure view;
storage, wrapped I/O, and invalid-response failures prepare the safe storage failure view. A
save/remove result must confirm the requested membership before success is shown. The profile
decorator translates collection failures into the existing overview failure view. An unsaved movie
is a normal membership result, and removing an already-absent saved entry remains idempotent.

Java tests under `src/test/java/data_access/supabase/`,
`src/test/java/data_access/account/SupabaseSavedMoviesDataAccessObjectTest.java`,
`src/test/java/interface_adapter/movie_api/MovieSessionSourceTest.java`, and
`src/test/java/app/MovieSupabaseBackendTest.java` exercise transport, proxy, session, and saved-row
contracts using local HTTP fixtures. No project account files or real credentials are used.

Feature regression tests include `SupabaseSavedMovieHttpIntegrationTest`,
`SupabaseSessionExpiryTest`, `SupabaseCommunityPersistenceIntegrationTest`,
`CommunityCloudFailureViewTest`, and `SupabaseStorageApplicationIntegrationTest`. The last fixture
uses the actual Swing controls and isolated child applications against a loopback Supabase contract,
covering cloud save/read/remove, cross-account isolation, restart, warning submission, and rejected
writes. It does not create hosted test accounts or modify real account files.

Run the focused storage regression suite with:

```sh
mvn -Pcloud-storage-tests -Dcheckstyle.skip test
```

The explicit profile limits test compilation/execution to these feature checks and their existing
regressions. Default builds retain the full test suite and Checkstyle enforcement. The starting
branch already has legacy account/CSV test constructor/interface mismatches and project-wide
Checkstyle failures; this change preserves teammates' formatting rather than rewriting their files.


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

For future deployment or maintenance by an authorized teammate:

1. The migration `supabase/migrations/20261203011900_movie_backend.sql` is already applied to the
   configured project. For a new project, review and apply it once using your migration workflow.
   Check for existing movie objects first; do not reapply an already-applied migration or overwrite
   a teammate's table/function with the same name. No Auth settings need changing.
2. In that project's Edge Function Secrets, confirm the provider key is stored as `dtdd` (case
   sensitive). Keep it there; never send it through chat or commit it.
3. From this project directory, deploy only this function:

   ```sh
   supabase functions deploy movie-api --project-ref grjgaxbhxhbtgburzosu --no-verify-jwt
   ```

   The function itself validates the public publishable key. The gateway JWT check is disabled
   because a modern publishable key is not a JWT; the owner-only saved table still uses Auth/RLS.
4. Use the target project's **default public publishable key** (`sb_publishable_...`) in the public
   application settings. Never use an admin key, a service-role key, a database password, or any
   Supabase dashboard login credentials there.
5. After a project change, replace the public URL and matching key together, then
   run `DDD_LIVE_TEST=true mvn clean verify spotless:check` to verify the configured API, panel,
   temporary local persistence, and credential-free packaged application against that deployment.
