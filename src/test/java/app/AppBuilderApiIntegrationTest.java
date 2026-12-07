package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises movie search, metadata, and cloud Save/Remove through the real application controls.
 *
 * <ul>
 *   <li>Input: isolated child applications and synthetic movie/Auth/storage HTTP endpoints.
 *   <li>Action: drives the existing Swing composition with the currently connected Supabase ports.
 *   <li>Output: assertions cover visible metadata, account isolation, failures, and confirmed
 *       writes.
 * </ul>
 *
 * <p>The shared fixture also covers persistence across process restarts. No hosted accounts, real
 * credentials, or project CSV files are accessed.
 */
class AppBuilderApiIntegrationTest {
  private SupabaseStorageApplicationIntegrationTest cloud;
  @TempDir Path directory;

  /** Starts the existing shared fixture in this test's own temporary directory. */
  @BeforeEach
  void startApplicationServices() throws Exception {
    cloud = new SupabaseStorageApplicationIntegrationTest();
    cloud.directory = directory;
    cloud.startProjectFixture();
  }

  /** Stops all synthetic services after the isolated application exits. */
  @AfterEach
  void stopApplicationServices() {
    cloud.stopProjectFixture();
  }

  /**
   * Scenario: movie metadata remains connected while account settings and logout still navigate.
   *
   * <ul>
   *   <li>Input: Alice's synthetic Supabase session and one provider movie with no poster.
   *   <li>Action: signs in, searches, opens details, visits and cancels settings, and signs out.
   *   <li>Output: the title/description match the HTTP response and only three provider calls
   *       occur.
   * </ul>
   */
  @Test
  void signedInSearchDetailsSettingsCancelAndLogoutUseCurrentCloudComposition() throws Exception {
    cloud.runScenario("api-account");
    assertMovieSearchAndDetailsOnly();
    assertEquals(0, cloud.movieWrites());
  }

  /**
   * Scenario: guests can browse metadata while account-owned saving requires authentication.
   *
   * <ul>
   *   <li>Input: guest Explore and a valid provider search/detail response.
   *   <li>Action: opens the movie, inspects Save's failure state, and requests My Profile.
   *   <li>Output: details remain readable, saving is disabled, and profile navigation returns to
   *       login.
   * </ul>
   */
  @Test
  void guestMetadataRemainsAvailableButSaveRequiresAnAuthenticatedAccount() throws Exception {
    cloud.runScenario("api-guest");
    assertMovieSearchAndDetailsOnly();
    assertEquals(0, cloud.movieWrites());
    assertEquals(0, cloud.aliceSavedCount());
  }

  /**
   * Scenario: a provider authentication failure must not display fallback catalogue results.
   *
   * <ul>
   *   <li>Input: a synthetic HTTP 401 with the provider's invalid-key error body.
   *   <li>Action: submits a query through the application search panel.
   *   <li>Output: the failure view appears, the result grid is empty, and no details/save is
   *       called.
   * </ul>
   */
  @Test
  void rejectedProviderSearchShowsFailureInsteadOfSampleMovies() throws Exception {
    cloud.configureMovieResponse(401, "{\"error\":\"invalid_api_key\"}", 200);
    cloud.runScenario("api-search-error");
    assertEquals(1, cloud.movieRequests().size());
    assertEquals(0, cloud.movieWrites());
  }

  /**
   * Scenario: an empty successful API response is a missing movie, not a storage failure.
   *
   * <ul>
   *   <li>Input: a provider returning HTTP 200 and an empty item array.
   *   <li>Action: submits the normal search query.
   *   <li>Output: no-results text replaces the grid and no movie details are requested.
   * </ul>
   */
  @Test
  void emptyProviderSearchPreparesTheExistingNoResultsView() throws Exception {
    cloud.configureMovieResponse(200, "[]", 200);
    cloud.runScenario("api-search-empty");
    assertEquals(1, cloud.movieRequests().size());
    assertEquals(0, cloud.movieWrites());
  }

  /**
   * Scenario: a search result can disappear from the provider before its details are opened.
   *
   * <ul>
   *   <li>Input: one valid search card followed by HTTP 404 for its selected identity.
   *   <li>Action: clicks View details.
   *   <li>Output: the missing-movie failure clears metadata and leaves Save disabled with no write.
   * </ul>
   */
  @Test
  void missingSelectedMovieShowsFailureAndCannotBeSaved() throws Exception {
    cloud.configureMovieResponse(200, null, 404);
    cloud.runScenario("api-details-missing");
    assertEquals(2, cloud.movieRequests().size());
    assertEquals(0, cloud.movieWrites());
  }

  /**
   * Scenario: details-page Save and Remove must both persist to the signed-in owner's table rows.
   *
   * <ul>
   *   <li>Input: Alice's active session, loaded metadata, and an initially empty saved collection.
   *   <li>Action: saves the movie and removes it using the same details-page action.
   *   <li>Output: one write and one deletion leave no row; the action returns to Save this movie.
   * </ul>
   */
  @Test
  void detailsSaveThenRemoveConfirmsCloudMembershipWithoutRefetchingMetadata() throws Exception {
    cloud.runScenario("api-save-remove-details");
    assertEquals(1, cloud.movieWrites());
    assertEquals(1, cloud.movieDeletes());
    assertEquals(0, cloud.aliceSavedCount());
    assertMovieSearchAndDetailsOnly();
  }

  /**
   * Scenario: the profile Remove button must operate on the same collection as details-page Save.
   *
   * <ul>
   *   <li>Input: Alice saves the selected provider movie through its details panel.
   *   <li>Action: opens the profile and removes its saved card.
   *   <li>Output: the card disappears, the stored row is deleted, and no metadata is refetched.
   * </ul>
   */
  @Test
  void profileRemoveDeletesTheMovieSavedFromItsDetailsPage() throws Exception {
    cloud.runScenario("api-save-remove-profile");
    assertEquals(1, cloud.movieWrites());
    assertEquals(1, cloud.movieDeletes());
    assertEquals(0, cloud.aliceSavedCount());
    assertMovieSearchAndDetailsOnly();
  }

  /**
   * Scenario: a rejected removal must preserve confirmed saved membership.
   *
   * <ul>
   *   <li>Input: one confirmed save and a cloud endpoint rejecting DELETE with HTTP 503.
   *   <li>Action: requests Remove from saved.
   *   <li>Output: the failure view appears and the saved row and Remove action remain intact.
   * </ul>
   */
  @Test
  void failedRemovalReportsTheErrorAndPreservesTheSavedMovie() throws Exception {
    cloud.rejectMovieRemovals();
    cloud.runScenario("api-remove-failure");
    assertEquals(1, cloud.movieWrites());
    assertEquals(1, cloud.movieDeletes());
    assertEquals(1, cloud.aliceSavedCount());
  }

  /**
   * Scenario: Alice's search state must not be visible after Bob signs in.
   *
   * <ul>
   *   <li>Input: Alice has an existing query, results, and selected metadata.
   *   <li>Action: signs out through the profile and signs in as Bob.
   *   <li>Output: Bob's query and results are empty without another provider search.
   * </ul>
   */
  @Test
  void switchingSupabaseAccountsResetsThePreviousAccountsSearch() throws Exception {
    cloud.runScenario("api-account-reset");
    assertMovieSearchAndDetailsOnly();
    assertEquals(0, cloud.movieWrites());
  }

  /**
   * Scenario: public browsing must be reset when the guest later authenticates.
   *
   * <ul>
   *   <li>Input: a guest query and populated result grid.
   *   <li>Action: returns to login and authenticates as Alice.
   *   <li>Output: the authenticated account starts with empty search controls and no extra API
   *       call.
   * </ul>
   */
  @Test
  void signingInAfterGuestBrowsingClearsGuestSearchState() throws Exception {
    cloud.runScenario("api-guest-login-reset");
    assertMovieSearchAndDetailsOnly();
  }

  /**
   * Scenario: the currently connected signup flow remains usable alongside movie composition.
   *
   * <ul>
   *   <li>Input: a new username/password and synthetic Supabase Auth/profile endpoints.
   *   <li>Action: submits signup and opens the authenticated profile.
   *   <li>Output: a cloud profile is created and no movie request or local account assertion is
   *       used.
   * </ul>
   */
  @Test
  void signupCreatesTheCloudProfileWithoutCallingTheMovieApi() throws Exception {
    cloud.runScenario("api-signup");
    assertEquals(1, cloud.profileCreates());
    assertTrue(cloud.movieRequests().isEmpty());
  }

  private void assertMovieSearchAndDetailsOnly() {
    // Search, details and ratings for the page, then the timeline reloads the provider reports.
    assertEquals(5, cloud.movieRequests().size());
    for (java.net.URI request : cloud.movieRequests()) {
      assertEquals("/functions/v1/movie-api", request.getPath());
    }
    assertEquals("action=search&query=Cloud+Fixture", cloud.movieRequests().get(0).getRawQuery());
    assertEquals("action=details&id=90001", cloud.movieRequests().get(1).getRawQuery());
    assertEquals("action=ratings&id=90001", cloud.movieRequests().get(2).getRawQuery());
    assertEquals("action=details&id=90001", cloud.movieRequests().get(3).getRawQuery());
    assertEquals("action=ratings&id=90001", cloud.movieRequests().get(4).getRawQuery());
  }
}
