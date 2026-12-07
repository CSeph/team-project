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
- As a user, I want to narrow down my search results (by genre, release year, or minimum rating) so that I can quickly find the exact movie I am looking for.
- As a user, I want to be informed when no movies match my search so that I know to try a different title.
- As a user, I want to see an overview of my profile, including my trigger preferences, thresholds, community activity, and saved movies, so that I can review my settings and activity in one place.
- As a user, I want to see every trigger warning and review I have contributed, including warnings I posted anonymously, so that I can keep track of how I have helped other viewers.
- As a user, I want to change my profile picture so that my account feels like my own.
- As a user, I want to browse every trigger category page by page or search that out and see which ones the app can detect automatically, so that I can choose the triggers that matter to me.
- As a user, I want every screen to share the same look and the same way back, so that the app feels familiar and I never get lost moving between pages.
### _Wenxiao_
- As a user, I want to submit a trigger warning for a selected piece of media so that I can help other users know when potentially difficult content occurs.
- As a user, I want to select Other and describe the content when the existing categories do not fit, so that I can still report the trigger warning.
- As a user, I want to submit a review on an individual user's trigger warning so that I can help make the single consolidated trigger warning for that event more accurate.
### _Catherine_
- As a user, I want to see a timeline of consolidated trigger warnings on a piece of media's page, with each triggering event shown only once so that I can understand when triggers occur without reading multiple duplicate warnings.
- As a user, I want to expand a consolidated warning to see each report that contributed to it, so I can understand what other viewers reported.
- As a user, I want to review an individual user-submitted report so that I can help improve the warning's accuracy.
- As a user, I want to filter the timeline by multiple trigger types, starting from my saved profile choices, so I can focus on warnings that matter to me.
### _Emirhan_
- As a user, I want to upload a subtitle file for a movie so that the app can find the triggers I selected in my profile.
- As a user, I want to see when each potential trigger starts and ends so that I can skip it or prepare myself.
- As a user, I want to see a confidence score for each potential trigger so that I know how reliable it is.
- As a user, I want to accept or reject each potential trigger so that false matches are ignored and only the accepted ones are saved as warnings for other users.
- As a user, I want the preview to pause before a trigger and let me watch, skip, or mute it so that I am not caught off guard.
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
- The user has navigated to the Edit Profile Settings page.
- The system has a list of available trigger categories and their associated settings, including severity thresholds 
and warning responses.
- The system can access the user's currently saved trigger preferences and profile picture.
Trigger: The user selects the option to edit their trigger preferences or selects the pen icon on their profile 
picture to personalize their account profile.

**Success outcome:** The system is able to display and save user's updated profile picture, trigger preferences, 
including selected trigger categories, severity thresholds, and warning responses on their profile overview.

**Main success scenario:**
1. The user navigates to the Edit Profile Settings page.
2. The system retrieves and displays the available trigger categories, identifies the triggers currently selected in the user's profile, and displays their saved settings.
3. The user selects or deselects trigger categories according to their preferences.
4. The user selects an individual trigger to configure its settings.
5. The system retrieves and displays the previously saved severity threshold and warning response for the selected trigger.
6. The user adjusts the severity threshold by dragging or selecting their preferred severity level.
7. The user selects or modifies the preferred warning response for the selected trigger.
8. The user repeats steps 4–7 for any other selected triggers they wish to configure.
9. To personalize their account, the user selects the pen icon on their profile picture.
10. The system prompts the user to choose an image in PNG, JPG, or GIF format.
11. The user selects an image.
12. The system validates the image and displays a preview in the round profile picture frame.
13. The user saves their profile settings.
14. The system validates the updated trigger preferences and profile picture.
15. The system saves the selected trigger categories, severity thresholds, warning responses, and profile picture to the user's account.
16. The system displays the updated trigger profile and new profile picture on the user's profile overview.

**Extensions:**
- **3a.** User makes no changes or chooses to undo changes.
  1. The system retains the previously saved profile settings. 
  2. Any unsaved changes are discarded. 
  3. The use case ends with the existing profile remaining unchanged.
- **6a.** User does not configure a severity threshold. 
  1. The system prompts the user to select a severity threshold. 
  2. The user adjusts the threshold or cancels the changes entirely.
- **7a.** User does not select a warning response.
  1. The system prompts the user to choose one of the available warning responses. 
  2. The user selects a warning response or cancels the changes entirely.
- **11a.** User cancels without selecting an image. 
  1. The system keeps the current profile picture. 
  2. The user may continue editing other profile settings.
- **12a.** Selected image is not a readable or valid image.
  1. The system displays the message: "Please select a valid image."
  2. The system retains the current profile picture. 
  3. The user may select another image.
- **13a.** User leaves the page without saving.
  1. The system discards all unsaved changes, including the image preview. 
  2. The system retains the previously saved trigger preferences and profile picture.
- **15a.** System cannot save the updated profile settings.
  1. The system informs the user that the changes could not be saved (e.g., due to a connection issue). 
  2. The system retains the previously saved trigger preferences and profile picture. 
  3. The user may attempt to save the changes again.
- **15b.** System cannot store the selected profile picture.
  1. The system informs the user that the profile picture could not be updated. 
  2. The system retains the previous profile picture. 
  3. The user may try selecting and saving another image.

**Notes:**
- Profile pictures are stored locally on the device where they were selected and do not automatically appear on the 
user's other computers.
- Changes to trigger preferences and profile picture are only reflected in the user's profile overview after successful 
saving.

## 2) Seph — Home Page Search, Profile Overview & Community Activity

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
  1. The system presents the available filter options (genre, release year, and minimum rating).
  2. The user selects one or more filters.
  3. The system displays only the results that match the selected filters.
  4. If no results match, the system informs the user, who may change or clear the filters.

### Use Case 5: View Profile Overview

**Primary actor:** User viewing their profile

**Preconditions:**
- The user is logged into their account.

**Trigger:** The user selects the profile icon on the home page.

**Success outcome:** The system displays the user's profile overview, including their profile picture and account information, saved trigger preferences and thresholds, community activity (warnings added and reviews given), and saved movies.

**Main success scenario:**
1. The user selects the profile icon on the home page.
2. The system retrieves the user's account information, profile picture, saved trigger preferences, thresholds, community activity, and saved movies.
3. The system displays the profile overview, with summary cards for saved movies, community activity, and active filters.
4. The system lists the user's community activity under "My warnings & reviews", newest first: every trigger warning the user submitted and every review they gave. Each entry names the movie and describes what was added or reviewed, for example "Added a Violence warning at 0:52-1:10".
5. The system marks warnings the user posted anonymously with "(anonymous)". Other users still cannot see who posted them.
6. The user reviews their profile information.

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
- **2c.** The system cannot retrieve the user's community activity.
  1. The system still displays the rest of the profile overview, with the activity list empty.
  2. The user may reopen the profile later to try again.
- **4a.** A movie in the activity is not one of the user's saved movies.
  1. The system identifies the movie by its reference instead of its title.
- **6a.** The user chooses to manage their preferences.
  1. The system displays the Edit Profile Settings page, where the user can update their trigger categories, thresholds, and warning responses (Use Case 3).
- **6b.** The user selects a saved movie.
  1. The system starts the View Movie Details use case (Use Case 6) for that movie.
- **6c.** The user chooses to sign out.
  1. The system signs the user out and displays the "My Account" page.
- **6d.** The user chooses to change their profile picture.
  1. The system starts the Personalize Account Profile use case (Use Case 14).

### Use Case 6: Browse Trigger Categories

**Primary actor:** User choosing which triggers to be warned about

**Preconditions:**
- The user is on the Edit Profile Settings page (Use Case 3).

**Trigger:** The Edit Profile Settings page opens.

**Success outcome:** The user can find any of the app's trigger categories, page by page or by search, and can tell which categories the app can also detect automatically in uploaded subtitles.

**Main success scenario:**
1. The system displays the full list of trigger categories in alphabetical order, six per page.
2. The system marks every category it can detect automatically in uploaded subtitles (Use Case 11) with an "Auto-detected in subtitles" badge, and explains the badge under the search box.
3. The system shows page buttons for the first page, the last page, and the pages around the current one, with "…" for skipped pages.
4. The user moves between pages.
5. The user types part of a category name into the search box.
6. The system shows only the matching categories, starting again from the first page.
7. The user selects a category and continues configuring it in Use Case 3.

**Extensions:**
- **6a.** No category exactly matches the search.
  1. The system suggests similar categories under "No exact matches. Did you mean:".
  2. If there are no similar categories either, the system shows "No triggers found.", and the user may change the search.
- **6b.** The user clears the search box.
  1. The system shows the full list again from the first page.


### UI Design System (Seph)
_Led by Seph, applied together with each screen's owner._

Every screen is built from one small set of shared Swing components, so the app looks and behaves the same everywhere and a style change is made in one place.

**Why:** Before the design system, each screen chose its own colours, fonts, and button styles, and the default Swing look differs between Windows and macOS. For example, macOS ignores a button's background colour, which left white text on a white button on teammates' Macs. Keeping the look in one class solves this once for every screen (Single Responsibility, Don't Repeat Yourself).

| Component | What it does | Used by |
|---|---|---|
| `UiTheme` | The single source of the palette (14 named colours such as `NAVY`, `BLUE`, `GREEN`, `ERROR`), fonts, and helpers: `label`, `flatButton`, `pill`, `card` / `RoundedPanel` | 19 classes across the view layer |
| `TopBar` | Navy title bar with the app name and the screen's own actions (for example "← Back to search") | 9 screens: Login, Sign Up, Search, Movie Details, Warning Details, Edit Profile, My Profile, Analyze Subtitles, community pages |
| `UiTheme.flatButton` | One button style that looks identical on Windows and macOS | Every primary and secondary button |
| `RoundedFieldBorder`, `RoundedSearchField` | Rounded text inputs | Search, Edit Profile |
| `PenButton` | Small round edit button | Profile picture (Use Case 14) |
| `MovieCardPanel` | White rounded movie card with poster, year · rating, and actions | Search results, saved movies on My Profile |

**Consistency rules applied to every screen:**
- A `TopBar` at the top, with one clear way back to the previous screen.
- Navy for headers, blue for actions, green for success, red for errors; nothing is coloured ad hoc.
- Content sits on white rounded cards over the light `PAGE` background.
- Readable labels instead of raw values (for example "High severity" rather than `HIGH`).

**Clean Architecture:** The design system lives entirely in the outermost `view` layer. Controllers, presenters, use cases, and entities never import it, so the look can change without touching any business rule. `Project Visuals/search-and-profile/ui-design-system.puml` shows the components and the screens that use them.

## 3) Toby — Selected Movie Page & Movie Metadata

### Use Case 7: View Movie Details
_(Draft based on the "Selected Movie Page" and "Metadata" parts of the app sketch — Toby to confirm.)_

**Primary actor:** User viewing a selected movie

**Preconditions:**
- The user has selected a movie from the search results or from their saved movies.

**Trigger:** The user selects a movie.

**Success outcome:** The movie page displays its metadata and consolidated trigger timeline, with an action to add a trigger report. Reports are not opened in a separate movie-wide list page.

**Main success scenario:**
1. The user selects a movie.
2. The system retrieves the movie's details from the movie database.
3. The system displays the movie's image, title, description, and additional metadata (e.g., release year, genre, runtime).
4. The system displays the movie's trigger warning timeline (Use Case 10) and allows the user to add a new trigger (Use Case 13)

**Extensions:**
- **2a.** The system cannot retrieve the movie's details.
  1. The system informs the user that the movie could not be loaded.
  2. The user may retry or return to the previous page.
- **3a.** Some of the movie's details are unavailable.
  1. The system displays the available details and marks the missing ones as unavailable.

### Use Case 8: Add Movie to Saved Movies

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

### Use Case 9: Remove Saved Movie from Profile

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

## 4) Catherine — Trigger Warning Timeline

### Use Case 10: View Consolidated Trigger Timeline

**Primary actor:** User viewing the selected media

**Preconditions:**
- The user has selected a piece of media.

**Trigger:** The user opens the selected media's page.

**Success outcome:** The user sees the current consolidated warnings for the selected movie, with profile warning types selected by default, timed events in chronological order, and untimed provider reports in a separate hideable section.

**Main success scenario:**
1. The user opens the selected movie page.
2. The system retrieves current user-submitted reports and Does the Dog Die reports for the movie.
3. The system loads the shared trigger categories from the database so categories stay consistent across profile settings, the report form, and the timeline.
4. The system consolidates reports for the same event while keeping different trigger categories as separate events.
5. The system loads the user's saved trigger types and sensitivity settings.
6. The system selects the profile's trigger types by default (all available types if the profile has no selected types), applies each type's saved severity threshold, and chooses each timed event's bound from that type's sensitivity: low uses Tightest, medium uses Average, and high uses Widest.
7. The system displays timed events chronologically and Does the Dog Die reports without timestamps underneath; the untimed section can be hidden.
8. The system shows visible counts and totals across all trigger types and sources.

**Extensions:**
- **2a.** No current reports are available.
  1. The system displays an empty timeline and explains that no reports are available; it does not imply that the movie has no triggering content.
- **2b.** The optional timeline cache cannot be saved.
  1. The system continues displaying the current reports fetched for this movie.
- **6a.** The user changes the trigger type or severity filters.
  1. The system opens a searchable checkbox menu with **Select all** and **Deselect all** controls.
  2. The user can select several types; an empty selection shows no types.
  3. The system filters the current timeline and preserves the movie page's scroll position.
- **6b.** The user clears filters.
  1. The system restores the profile's selected types, clears the severity threshold, and returns the time-bound selector to **My profile**.
- **6c.** The user chooses a time bound.
  1. **Tightest** shows the narrowest agreed estimate; **Average** shows the weighted average; **Widest** spans the outer reported range; **My profile** chooses a bound from the user's saved sensitivity.
- **8a.** No warnings match the filters.
  1. The system tells the user that no trigger warnings were found, without implying that the media is free of triggering content.
  2. The user may change or clear the filter.

The displayed consolidation score reflects report count, agreement between reports, and attached reviews. It is a heuristic, not a probability supplied by Does the Dog Die.

### Use Case 11: View Consolidated Trigger Warning Details

**Primary actor:** User viewing a consolidated trigger warning

**Preconditions:**
- The user is viewing the trigger timeline of a piece of media (Use Case 9).
- The timeline shows a consolidated warning that has at least one user-submitted report (which makes the **Expand reports** button viewable).

**Trigger:** The user selects **Expand reports** on a consolidated warning.

**Success outcome:** The user sees the consolidated warning and its contributing reports, with a **Review this report** button on each user-submitted report to begin the review flow (Use Case 13).

**Main success scenario:**
1. The user selects **Expand reports** on a consolidated warning.
2. The system loads and displays the consolidated warning and its contributing reports.
3. Each user-submitted report has a **Review this report** button to start the review flow (Use Case 13), and the user may otherwise return to the timeline.

**Extensions:**
- **2a.** The consolidated warning or its contributing reports cannot be loaded.
  1. The system shows an error and lets the user retry or return to the timeline.

## 5) Emirhan — Upload Your Own Media

### Use Case 12: Analyze Uploaded Subtitles

**Primary actor:** A user who wants to know where triggers occur in a movie.

**Preconditions:**
- The user has an SRT subtitle file for the movie.
- To save warnings, the user is signed in and opened Analyze from a movie's details page.

**Trigger:** The user selects **Analyze subtitles** on a movie's details page (or **Upload** from Explore) and chooses an SRT file.

**Success outcome:** The user sees the potential triggers for their selected categories, with timestamps and confidence scores, can preview the movie's captions with pauses before triggers, and saves the accepted triggers as community warnings for the movie.

**Main success scenario:**
1. The user chooses an SRT subtitle file and selects **Analyze**.
2. The system parses the file into timestamped caption segments.
3. The system retrieves the user's selected trigger categories and their warning responses (show warning, skip, or mute) from their profile.
4. The system checks each caption segment for the selected categories and gives each match a confidence score.
5. The system displays the potential triggers in time order with start and end times, category, caption, matched word, confidence, and the user's warning response, marked as potential rather than guaranteed.
6. The user reviews the triggers in the **Playback Preview**, which pauses before each trigger according to the user's warning response.
7. The user accepts or rejects each potential trigger (all are accepted by default); rejected triggers are ignored in the preview.
8. The user selects **Save accepted warnings**.
9. The system saves the accepted triggers as community warnings for the movie, where other users can see them.

**Extensions:**
- **1a.** The file cannot be read.
  1. The system shows "Could not open the file" and the user can choose another file.
- **2a.** The file is not a valid SRT file (e.g., malformed timestamps) or has no captions.
  1. The system informs the user that the file is invalid and the use case ends.
- **3a.** The user has not selected any trigger categories.
  1. The system checks all available categories instead.
- **4a.** No potential triggers are found.
  1. The system shows "No potential triggers were found." and the use case ends.
- **6a.** The trigger's response is **show warning**.
  1. The preview pauses before it and offers **Watch**, **Skip**, **Mute**, or **Not a trigger**.
- **6b.** The trigger's response is **skip**.
  1. The preview pauses and offers **Skip** (default), **Watch anyway**, or **Not a trigger**.
- **6c.** The trigger's response is **mute**.
  1. The preview does not pause and hides that caption.
- **6d.** The user selects **Not a trigger**.
  1. The system rejects that trigger (continue with step 7).
- **8a.** No movie is selected, or the results belong to a different movie.
  1. Saving is disabled until the current movie's subtitles are analyzed.
- **8b.** The user is not signed in.
  1. The system shows "Sign in to save warnings."
- **8c.** No triggers are accepted.
  1. The system shows "Accept at least one trigger first."
- **9a.** Saving fails partway (e.g., network error).
  1. The system reports how many warnings could not be saved.
  2. The user selects **Save** again; only the remaining warnings are saved, and none are saved twice.

## 6) Wenxiao — Submit a New Trigger & Review Form

### Use Case 13: Submit Trigger Warning

**Primary actor:** A signed-in user who wants to warn others about triggering content.

**Preconditions:**

- The user is signed in.
- The user is viewing a movie’s details.

**Trigger:** The user selects “Add Trigger Warning” from the movie’s details.

**Success outcome:** The system records the warning for the selected movie under the signed-in user’s account and confirms submission.

**Main success scenario:**

1. The system displays the warning form, including the fixed list of trigger categories.
2. The user selects a category and severity, enters a start time and end time in HH:mm:ss, and describes the triggering content. The user can post anonymously and can mark the description as containing spoilers.
3. The user submits the warning.
4. The system validates the required fields and checks that the start time is earlier than the end time.
5. The system saves the warning for the selected movie and records the signed-in user as its author.
6. The system confirms the submission. When the user returns to Movie Details, the Community timeline reloads the movie’s reports.

**Extensions:**

- **1a.** The user has a saved draft for this movie.
  1. The system offers to restore the saved draft or start fresh.
  2. The user restores the saved fields, including the spoiler setting, or starts with an empty form.
  3. The use case resumes at step 2.
- **2a.** No listed category fits.
  1. The user selects Other and explains the trigger in the description.
  2. The use case resumes at step 3.
- **3a.** The user cancels before submitting.
  1. If there is a saved draft, the user can keep editing, keep the saved version, or delete it.
  2. If the user leaves the form, the system discards unsaved edits and returns to the warning list.
- **3b.** The user returns to the movie details or closes the app with unsaved edits.
  1. The system offers to keep editing, save a draft, or discard unsaved changes.
  2. If the user saves, the draft remains on this device for the same account and movie, including after a restart. If the user discards unsaved edits, the last saved draft is kept.
- **4a.** The form is incomplete or invalid.
  1. The system identifies the missing or invalid input and keeps the entered values.
  2. The user corrects the input and returns to step 3.
- **5a.** The system cannot save the warning.
  1. The system reports the failure and keeps the entered values.
  2. The user can retry from step 3 or cancel.

**Viewing a spoiler-marked warning:** Readers can see the category, severity, and timestamps. The description stays hidden in the list preview and when the details first open. In the details, the reader can select “Reveal spoiler” to read it.

### Use Case 14: Review an Individual User Report

**Primary actor:** User reviewing one contributing report

**Preconditions:**
- The user has expanded a consolidated event (Use Case 10).
- At least one contributing report was submitted by a user.

**Trigger:** The user selects **Review this report** on one individual user report.

**Success outcome:** The review is saved against that individual report and the movie timeline is marked for refresh.

**Main success scenario:**
1. The user expands a consolidated event and reads its contributing reports.
2. The user selects **Review this report** on the specific report they want to assess.
3. The system presents optional ratings for the report's timing, description, and severity.
4. The user submits one or more ratings.
5. The system saves the review against that report ID and invalidates the affected timeline cache.
6. The system confirms the review and returns the user to the expanded report details.

**Extensions:**
- **2a.** The selected report came from Does the Dog Die.
  1. The system does not offer a review action for provider reports.
- **4a.** The user submits no ratings.
  1. The system does not save an empty review and leaves the report details open.
- **5a.** The review cannot be saved.
  1. The system reports the failure and leaves the details available for retry.

---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case |
|-------------|--------------|
| Sarina | Create Account |
| Sarina | Login to an Account |
| Sarina | Edit Trigger Profile Settings |
| Seph | Search for a Movie |
| Seph | View Profile Overview |
| Seph | Browse Trigger Categories |
| Toby | View Movie Details |
| Toby | Add Movie to Saved Movies |
| Toby | Remove Saved Movie from Profile |
| Catherine | View Consolidated Trigger Timeline |
| Catherine | View Consolidated Trigger Warning Details |
| Emirhan | Analyze Uploaded Subtitles |
| Wenxiao | Submit Trigger Warning |
| Wenxiao | Review an Individual User Report |
---
## Entities
### Account
- **`User`**: Represents a registered user account, holding login credentials, an optional profile picture, and a `TriggerProfile`.
- **`UserFactory`**: Factory for creating `User` instances.

### Media & Warnings
- **`Media`**: Interface representing a piece of media (such as a movie or book) with an ID, title, description, and genres.
- **`Movie`**: Implements `Media`, storing movie metadata (title, release year, genres, rating, overview, poster) and associated warnings.
- **`MovieWarning`**: Represents a trigger warning report returned from DoesTheDogDie, including category, description, optional timestamps, and severity.
- **`TriggerLocation`**: Interface representing where a trigger occurs in a piece of media, with implementations for timed intervals (`TimeSpanLocation`), or untimed/whole-media warnings (`UnspecifiedLocation`).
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
This project follows Clean Architecture. See [ARCHITECTURE.md](ARCHITECTURE.md) for an overview of the layer boundaries, package layout, composition root, and how to trace a feature end-to-end.

---

## Graphics
All graphics including Design Diagrams, UML Class Diagrams and Sequence Diagrams are in the folder 'Project Visuals.'

- **Seph (Use Cases 4 and 5):** `Project Visuals/search-and-profile/` has a Clean Architecture class diagram for search (`04-search-movie-class.puml`, Strategy filters) and for the profile overview (`05-view-profile-overview-class.puml`, Decorator), a sequence diagram for each use case plus `05-my-community-activity-sequence.puml` for the community activity steps of Use Case 5, and `ui-design-system.puml` for the shared UI components.

---
## Movie API and Supabase

The default application uses the Supabase movie proxy configured in
`src/main/resources/movie-supabase.properties`. That file contains public connection settings; the
Does the Dog Die API key remains in the server's Edge secret and is not bundled with the app.
Guest movie searches are available, while private account features use the signed-in Supabase
session. Runtime overrides are `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, and
`SUPABASE_MOVIE_FUNCTION`.

Run `mvn -Psupabase clean verify`, then start the app with
`java -jar target/TeamProject-1.0-SNAPSHOT.jar`. A direct provider setup is available for local
development when Supabase settings are absent; it uses `DDD_API_KEY` or
`src/main/resources/movie-api.properties`. A configured proxy failure does not fall back to direct
provider requests.

The movie API is [Does the Dog Die](https://www.doesthedogdie.com/api/3.0). Its reports are combined
with user reports on the movie timeline. The Supabase database stores shared trigger categories,
user reports, per-report reviews, saved movies, preferences, and the optional timeline cache.

Profile settings, the report form, and timeline filters use the same category rows from
`community_trigger_categories`. Does the Dog Die topics are mapped to those categories; unmatched
topics are assigned to Other.

The timeline fetches current reports whenever a movie page opens. `media_timelines` and
`consolidated_warnings` are an optional per-account cache; cache failures do not stop current
reports from appearing. A submitted or edited user report invalidates cached timelines so other
accounts see the updated data. Apply
`supabase/migrations/20261205150000_community_report_timeline_invalidation.sql` to enable that
invalidation. Review storage is defined in
`supabase/migrations/20261205140000_community_warning_reviews.sql`.

The category filter is a searchable multi-select with **Select all** and **Deselect all**; clearing
filters restores the profile's selected types. Timed events use the bound selected by the user's
profile sensitivity. Does the Dog Die reports without timestamps appear in the hideable untimed
section. The displayed consolidation score is a heuristic based on report count, report agreement,
and reviews; it is not a probability supplied by Does the Dog Die.

See the run configuration above for how to launch the Supabase-backed app.

---
## How to Run

Open `pom.xml` as a Maven project in IntelliJ and select a Java SDK version 11 or newer.
Open `src/main/java/app/Main.java` and click the Run arrow beside `main` to start the application.

For Checkstyle, formatting, and tests, follow the [Java quality checks guide](code/checkstyle/README.md).
The quality tools run with Maven on JDK 11; the guide covers macOS, Linux, Windows, and IntelliJ.

`SupabaseConfig` loads the existing `movie-supabase.properties` resource without manually entering
environment variables. Deployment overrides remain available through `SUPABASE_URL` and
`SUPABASE_KEY` (or `SUPABASE_PUBLISHABLE_KEY`).
Users need an account in this application for private account features; they do not need a
Supabase dashboard account, an IntelliJ database connection, or the provider's private API key.

To inspect hosted records, open the project's **Table Editor** and choose `profiles` or
`trigger_preferences`; Auth accounts are under **Authentication → Users**. On this branch, new
saved movies use `movie_saved_items`, and submitted warnings use `community_trigger_warnings`.
Existing CSV/TSV files remain untouched and are not automatically imported. Warning drafts stay local;
comment submission and accuracy-review integration remain unchanged.

---

## Additional Project Information

- **Link to Slides:** https://docs.google.com/presentation/d/17c_46VmWSpbKd_MX34flg0v0Y5wzYPyVLOiRjhtNk8g/edit?usp=sharing
- **Link to Figma:** https://www.figma.com/design/lfOflhqLBI4IXYdahOSp75/CSC207?node-id=0-1&t=gU9uKzAxIxzfKBMN-1  
- **Integration outputs:** [MovieJsonOutput](src/main/java/interface_adapter/movie_api/MovieJsonOutput.java)
  provides movie search and details as JSON using API field names.
  [MovieMetadataPanel](src/main/java/view/MovieMetadataPanel.java) is a reusable Swing details panel.
- **API credential:** The DTDD key is stored in the Supabase `movie-api` Edge Function secret named
  `dtdd`. The application contains public connection settings.
- **Profile pictures:** Pictures are stored locally in `profile_pictures/` and do not synchronize
  across devices.
