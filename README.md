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

### Use Case 10: Submit Trigger Warning Feedback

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

This section follows the Community numbering in the updated use-case draft. Catherine owns viewing consolidated warnings and submitting accuracy feedback (UC10 and UC11 in that draft, titled “View and Review Consolidated Trigger Warnings” and “Submit Trigger Warning Feedback” above). Viewing warning details requires no feedback or comment. Accuracy feedback is optional and separate from the UC14 text comment.

The shared Supabase database has tables for categories, warnings, and comments. The Supabase data access adapter uses the current app user’s Supabase Auth access token. The current Swing startup uses the shared Supabase adapter for signed-in Community contributions. Drafts are saved locally. Movie Details shows signed-in users a Community warning timeline for the selected movie. Hover over a marked range to see the category, severity, timing, and description. Spoiler descriptions stay hidden on the timeline and can be revealed from the Community warning details. Returning from Community reloads the timeline so new reports appear. Authors can choose Post anonymously. Named reports show the submitter’s username, the number of distinct movies whose warnings they have reviewed, and the total likes on their named warnings. Anonymous reports hide the name and author activity. Both show the submission date when available. A signed-in user can like a warning once. Authors can delete their own named or anonymous warnings from the details page after confirming. Deleting a warning also removes its reviews, likes, and comments. The `20261204235000_community_warning_author_names.sql` migration enables username lookup for existing and new reports; unavailable names appear as “Unknown user”. When the movie runtime is unavailable, the scale uses the latest reported timestamp. In Community warning details, signed-in users can submit one accuracy review per warning. The confidence score will be displayed when the separate confidence provider is connected. Answers are stored in Supabase; the UI shows a confirmation or a retry message. Consolidated AI results use separate wiring. UC14 has a separate comment interactor and storage support, with the comment screen pending.

### Use Case 12: Submit Trigger Warning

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

### Use Case 14: Comment on a Trigger Warning

**Implementation status:** The comment use case and storage support are implemented. The comment form and display are pending.

**Primary actor:** A signed-in user who wants to add context to a warning.

**Preconditions:**

- The user is signed in.
- The user is viewing an existing warning.

**Trigger:** The user selects “Add Comment” for the warning.

**Success outcome:** The system saves and displays the comment under the selected warning.

**Main success scenario:**

1. The system displays the comment form.
2. The user writes and submits a comment.
3. The system checks that the comment contains text and has at most 1,000 characters.
4. The system saves the comment under the selected warning and records the signed-in user as its author.
5. The system displays the comment under the warning.

**Extensions:**

- **3a.** The comment is empty or too long.
  1. The system identifies the validation issue.
  2. The user edits the comment and returns to step 2.
- **4a.** The system cannot save the comment.
  1. The system reports the failure and keeps the comment text so the user can retry or cancel.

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
| Wenxiao | Comment on a Trigger Warning (comment interface pending) |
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
## All graphics including Design Diagrams, UML Class Diagrams and Sequence Diagrams are in the folder 'Project Visuals'
---
## How to Run

Open `pom.xml` as a Maven project in IntelliJ and select a Java SDK version 11 or newer.
Select **Main (Supabase)** from the run configuration dropdown and click Run. The shared
configuration is `.run/Main_Supabase.run.xml`; it uses the bundled public project settings.

Running `app.Main` directly also works without manually entering environment variables:
`SupabaseConfig` loads the existing `movie-supabase.properties` resource. Deployment overrides
remain available through `SUPABASE_URL` and `SUPABASE_KEY` (or `SUPABASE_PUBLISHABLE_KEY`).
Users need an account in this application for private account features; they do not need a
Supabase dashboard account, an IntelliJ database connection, or the provider's private API key.

To inspect hosted records, open the project's **Table Editor** and choose `profiles` or
`trigger_preferences`; Auth accounts are under **Authentication → Users**. On this branch, new
saved movies use `movie_saved_items`, and submitted warnings use `community_trigger_warnings`.
Existing CSV/TSV files remain untouched and are not automatically imported. Warning drafts stay local;
comment submission and accuracy-review integration remain unchanged.

---
## Notes
Link to Slides: https://docs.google.com/presentation/d/17c_46VmWSpbKd_MX34flg0v0Y5wzYPyVLOiRjhtNk8g/edit?usp=sharing

Link to Figma: https://www.figma.com/design/lfOflhqLBI4IXYdahOSp75/CSC207?node-id=0-1&t=gU9uKzAxIxzfKBMN-1

## Additional Project Information

- **Integration outputs:** [MovieJsonOutput](src/main/java/interface_adapter/movie_api/MovieJsonOutput.java)
  provides movie search and details as JSON using API field names.
  [MovieMetadataPanel](src/main/java/view/MovieMetadataPanel.java) is a reusable Swing details panel.
- **API credential:** The DTDD key is stored in the Supabase `movie-api` Edge Function secret named
  `dtdd`. The application contains public connection settings.
- **Profile pictures:** Pictures are stored locally in `profile_pictures/` and do not synchronize
  across devices.
