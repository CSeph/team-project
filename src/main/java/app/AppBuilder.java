package app;

import data_access.InMemoryAnalysisResultsDataAccessObject;
import data_access.SrtCaptionSource;
import data_access.account.SupabaseSavedMoviesDataAccessObject;
import data_access.account.TriggerPreferencesAdapter;
import data_access.profile.CommunityActivitySummaries;
import data_access.profile.CurrentUserSelectedTriggersDataAccessObject;
import data_access.profile.InMemoryProfileDataAccessObject;
import data_access.profile.LocalProfilePictureStore;
import data_access.profile.LoggedInUserProfileDataAccessObject;
import data_access.profile.ProfilePictureSavingTriggerProfileDataAccessObject;
import data_access.profile.SavedMoviesProfileDataAccessObject;
import data_access.supabase.SupabaseAuthDataAccessObject;
import data_access.supabase.SupabaseChangePasswordUserDataAccessObject;
import data_access.supabase.SupabaseConfig;
import data_access.supabase.SupabaseHttpClient;
import data_access.supabase.SupabaseLoginUserDataAccessObject;
import data_access.supabase.SupabaseProfileDataAccessObject;
import data_access.supabase.SupabaseSession;
import data_access.supabase.SupabaseSignupUserDataAccessObject;
import data_access.supabase.SupabaseTriggerProfileDataAccessObject;
import data_access.supabase.TriggerCategoryCatalog;
import data_access.timeline.RuleBasedTriggerCategoryMapper;
import data_access.timeline.SupabaseTimelineDataAccess;
import data_access.trigger_warning.SupabaseCommunityWarningDataAccessObject;
import data_access.trigger_warning.SupabaseDetectionWarningDataAccessObject;
import detection.DefaultLexicon;
import detection.KeywordTriggerDetector;
import entity.TriggerCategory;
import interface_adapter.ViewManagerModel;
import interface_adapter.ViewManagerModelListener;
import interface_adapter.account.logged_in.ChangePasswordController;
import interface_adapter.account.logged_in.ChangePasswordPresenter;
import interface_adapter.account.logged_in.LoggedInViewModel;
import interface_adapter.account.login.LoginController;
import interface_adapter.account.login.LoginPresenter;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.account.logout.LogoutController;
import interface_adapter.account.logout.LogoutPresenter;
import interface_adapter.account.settings.EditTriggerProfileController;
import interface_adapter.account.settings.EditTriggerProfilePresenter;
import interface_adapter.account.settings.EditTriggerProfileViewModel;
import interface_adapter.account.signup.SignupController;
import interface_adapter.account.signup.SignupPresenter;
import interface_adapter.account.signup.SignupViewModel;
import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.AnalyzePresenter;
import interface_adapter.analyze.AnalyzeViewModel;
import interface_adapter.analyze.SaveDetectionsController;
import interface_adapter.analyze.SaveDetectionsPresenter;
import interface_adapter.movie_api.MovieSessionSource;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.navigation.ViewManagerSwitcher;
import interface_adapter.navigation.ViewSwitcher;
import interface_adapter.profile_overview.ProfileOverviewController;
import interface_adapter.profile_overview.ProfileOverviewPresenter;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import interface_adapter.search_movie.SearchMovieViewModel;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelinePresenter;
import interface_adapter.timeline.TimelineViewModel;
import interface_adapter.timeline.WarningDetailsController;
import interface_adapter.timeline.WarningDetailsPresenter;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import use_case.account.change_password.ChangePasswordInputBoundary;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileInteractor;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputBoundary;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.account.login.LoginInputBoundary;
import use_case.account.login.LoginInteractor;
import use_case.account.login.LoginOutputBoundary;
import use_case.account.logout.LogoutInputBoundary;
import use_case.account.logout.LogoutInteractor;
import use_case.account.logout.LogoutOutputBoundary;
import use_case.account.signup.SignupInputBoundary;
import use_case.account.signup.SignupInteractor;
import use_case.account.signup.SignupOutputBoundary;
import use_case.analyze.AnalyzeInteractor;
import use_case.mainpage_overview.OverviewInteractor;
import use_case.review_warning.ReviewWarningInputData;
import use_case.review_warning.ReviewWarningInteractor;
import use_case.review_warning.ReviewWarningOutputBoundary;
import use_case.save_detections.SaveDetectionsInteractor;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.submit_warning.SubmitWarningInteractor;
import use_case.timeline.SmartWarningConsolidator;
import use_case.timeline.ViewTimelineInteractor;
import use_case.timeline.ViewWarningDetailsInteractor;
import view.AnalyzeView;
import view.CommunityWarningsView;
import view.CommunityWarningsView.AccuracyReviewAction;
import view.EditTriggerProfileView;
import view.LoggedInView;
import view.LoginView;
import view.MovieMetadataPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;
import view.SignupView;
import view.TopBar;
import view.TriggerTimelinePanel;
import view.UiTheme;
import view.ViewManager;
import view.WarningDetailsPage;

/** Assembles the account, movie, profile, community, and Analyze Swing features. */
public class AppBuilder {

  private static final String COMMUNITY_VIEW = "community warnings";

  private CommunityWarningsView activeCommunityWarnings;
  private java.util.function.Consumer<String> timelineSubmissionRefresh = mediaId -> {};
  private final JPanel communityCard = new JPanel(new BorderLayout());

  private final CommunityWarningsView.Drafts communityDrafts =
      new CommunityWarningsView.Drafts(
          Path.of(System.getProperty("user.home"), ".trigger-warnings", "drafts"));
  private final JPanel cardPanel = new JPanel();
  private final CardLayout cardLayout = new CardLayout();

  final ViewManagerModel viewManagerModel = new ViewManagerModel();

  ViewManager viewManager = new ViewManager(cardPanel, cardLayout, viewManagerModel);

  // Shared Supabase components.
  private SupabaseHttpClient supabaseHttpClient;
  private SupabaseAuthDataAccessObject supabaseAuthDataAccessObject;
  private SupabaseProfileDataAccessObject supabaseProfileDataAccessObject;
  private SupabaseSignupUserDataAccessObject supabaseSignupDataAccessObject;
  private SupabaseChangePasswordUserDataAccessObject supabaseChangePasswordDataAccessObject;

  private ProfileOverviewController profileOverviewController;

  // Profile pictures chosen on this computer, shared by account settings and the profile page.
  private final LocalProfilePictureStore profilePictures =
      new LocalProfilePictureStore(Path.of("profile_pictures"));

  private SignupView signupView;
  private SignupViewModel signupViewModel;

  private LoginViewModel loginViewModel;
  private LoginView loginView;
  private LoginController loginController;

  private LoggedInViewModel loggedInViewModel;
  private LoggedInView loggedInView;

  private SearchMovieViewModel searchMovieViewModel;
  private SearchMovieView searchMovieView;

  private ProfileOverviewViewModel profileOverviewViewModel;
  private ProfileOverviewView profileOverviewView;

  private final ViewSwitcher viewSwitcher = new ViewManagerSwitcher(viewManagerModel);

  private EditTriggerProfileViewModel editTriggerProfileViewModel;
  private EditTriggerProfileView editTriggerProfileView;
  private EditTriggerProfileController editTriggerProfileController;

  // Settings and Analyze share the same authenticated preference adapter.
  private TriggerProfileDataAccessInterface triggerProfileDataAccess;

  private final InMemoryAnalysisResultsDataAccessObject analysisResults =
      new InMemoryAnalysisResultsDataAccessObject();

  private AnalyzeViewModel analyzeViewModel;
  private AnalyzeView analyzeView;

  private SavedMoviesDataAccessInterface savedMovies;
  private ViewManagerModelListener searchSessionObserver;

  /** Creates the card-layout container used by subsequent feature installation calls. */
  public AppBuilder() {
    // Start every screen from the full Supabase category list (kept in code so it works before
    // sign-in and offline); signed-in reads then replace it with the live table.
    entity.TriggerCategoryCatalog.replaceFromDatabase(TriggerCategoryCatalog.all());
    cardPanel.setLayout(cardLayout);
  }

  /** Supplies an alternate saved-movie port before dependent features are installed. */
  public AppBuilder withSavedMovies(SavedMoviesDataAccessInterface store) {
    savedMovies = Objects.requireNonNull(store);
    return this;
  }

  private SupabaseSignupUserDataAccessObject supabaseSignupDataAccessObject() {

    if (supabaseSignupDataAccessObject == null) {

      if (!SupabaseConfig.isConfigured()) {
        throw new IllegalStateException("Supabase environment variables are not configured.");
      }

      supabaseHttpClient =
          new SupabaseHttpClient(SupabaseConfig.SUPABASE_URL, SupabaseConfig.SUPABASE_KEY);

      supabaseAuthDataAccessObject = new SupabaseAuthDataAccessObject(supabaseHttpClient);

      supabaseProfileDataAccessObject =
          new SupabaseProfileDataAccessObject(supabaseHttpClient, supabaseAuthDataAccessObject);

      supabaseSignupDataAccessObject =
          new SupabaseSignupUserDataAccessObject(
              supabaseAuthDataAccessObject, supabaseProfileDataAccessObject);
    }

    return supabaseSignupDataAccessObject;
  }

  private SupabaseChangePasswordUserDataAccessObject supabaseChangePasswordDataAccessObject() {

    supabaseSignupDataAccessObject();

    if (supabaseChangePasswordDataAccessObject == null) {
      supabaseChangePasswordDataAccessObject =
          new SupabaseChangePasswordUserDataAccessObject(
              supabaseAuthDataAccessObject, supabaseHttpClient);
    }

    return supabaseChangePasswordDataAccessObject;
  }

  /** Creates the signup view/model and registers their named application card. */
  public AppBuilder addSignupView() {
    signupViewModel = new SignupViewModel();
    signupView = new SignupView(signupViewModel);
    cardPanel.add(signupView, SignupViewModel.VIEW_NAME);
    return this;
  }

  /** Creates the login view/model and registers their named application card. */
  public AppBuilder addLoginView() {
    loginViewModel = new LoginViewModel();
    loginView = new LoginView(loginViewModel);
    cardPanel.add(loginView, LoginViewModel.VIEW_NAME);
    return this;
  }

  /** Creates the signed-in account view/model and registers their application card. */
  public AppBuilder addLoggedInView() {
    loggedInViewModel = new LoggedInViewModel();
    loggedInView = new LoggedInView(loggedInViewModel);
    cardPanel.add(loggedInView, LoggedInViewModel.VIEW_NAME);
    return this;
  }

  /** Connects signup input controls to the existing account store and presenters. */
  public AppBuilder addSignupUseCase() {

    final SignupOutputBoundary output =
        new SignupPresenter(viewManagerModel, signupViewModel, loginViewModel);

    final SignupInputBoundary interactor =
        new SignupInteractor(supabaseSignupDataAccessObject(), output);

    final SignupController controller = new SignupController(interactor);

    signupView.setSignupController(controller);

    return this;
  }

  /** Connects login controls to Supabase authentication and the existing navigation presenter. */
  public AppBuilder addLoginUseCase() {

    supabaseSignupDataAccessObject();

    final SupabaseLoginUserDataAccessObject loginDataAccess =
        new SupabaseLoginUserDataAccessObject(supabaseAuthDataAccessObject);

    final LoginOutputBoundary output =
        new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel);

    final LoginInputBoundary interactor = new LoginInteractor(loginDataAccess, output);

    loginController = new LoginController(interactor);

    loginView.setLoginController(loginController);
    signupView.setLoginController(loginController);

    return this;
  }

  /** Connects the account password controls to the existing authenticated password port. */
  public AppBuilder addChangePasswordUseCase() {

    supabaseSignupDataAccessObject();

    final SupabaseChangePasswordUserDataAccessObject passwordDataAccess =
        supabaseChangePasswordDataAccessObject();

    final ChangePasswordOutputBoundary output = new ChangePasswordPresenter(loggedInViewModel);

    final ChangePasswordInputBoundary interactor =
        new ChangePasswordInteractor(passwordDataAccess, output);

    final ChangePasswordController controller = new ChangePasswordController(interactor);

    loggedInView.setChangePasswordController(controller);

    return this;
  }

  /** Connects profile sign-out to session cleanup and the existing logout presenter. */
  public AppBuilder addLogoutUseCase() {

    supabaseSignupDataAccessObject();

    final LogoutOutputBoundary output =
        new LogoutPresenter(
            viewManagerModel, loggedInViewModel, loginViewModel, profileOverviewViewModel);

    final LogoutInputBoundary interactor =
        new LogoutInteractor(
            new use_case.account.logout.LogoutUserDataAccessInterface() {
              @Override
              public String getCurrentUsername() {
                return supabaseAuthDataAccessObject.getCurrentUsername();
              }

              @Override
              public void logout() {
                try {
                  supabaseAuthDataAccessObject.logout();
                } catch (java.io.IOException exception) {
                  // Auth clears its local session even if remote logout fails.
                } catch (IllegalStateException exception) {
                  // A failed remote revocation must not prevent local sign-out.
                } catch (InterruptedException exception) {
                  Thread.currentThread().interrupt();
                }
              }
            },
            output);

    final LogoutController controller = new LogoutController(interactor);

    profileOverviewView.setLogoutController(controller);

    return this;
  }

  /** Creates the movie-search card and its upload/navigation callbacks. */
  public AppBuilder addSearchMovieView() {
    searchMovieViewModel = new SearchMovieViewModel();
    searchMovieView = new SearchMovieView(searchMovieViewModel);

    searchMovieView.setMovieSelectedAction(movieId -> showComingSoon("Movie Details (Toby)"));

    searchMovieView.setUploadAction(
        () -> {
          analyzeView.setMovie(null, null);
          viewSwitcher.switchTo(AnalyzeViewModel.VIEW_NAME);
        });

    cardPanel.add(searchMovieView, SearchMovieViewModel.VIEW_NAME);

    return this;
  }

  /** Creates the profile card and registers its movie and preference navigation callbacks. */
  public AppBuilder addProfileOverviewView() {
    profileOverviewViewModel = new ProfileOverviewViewModel();
    profileOverviewView = new ProfileOverviewView(profileOverviewViewModel);

    profileOverviewView.setMovieSelectedAction(movieId -> showComingSoon("Movie Details (Toby)"));

    profileOverviewView.setManagePreferencesAction(
        () -> editTriggerProfileController.loadPreferences());

    cardPanel.add(profileOverviewView, ProfileOverviewViewModel.VIEW_NAME);

    return this;
  }

  private void showCommunityWarnings(String movieId, boolean openSubmitForm) {
    showCommunityWarnings(movieId, openSubmitForm, null);
  }

  private void showCommunityWarnings(String movieId, boolean openSubmitForm, String warningId) {

    supabaseSignupDataAccessObject();

    final SupabaseSession session = supabaseAuthDataAccessObject.getCurrentSession();
    if (session == null) {
      JOptionPane.showMessageDialog(
          cardPanel,
          "Sign in to add a trigger report.",
          "Trigger reports",
          JOptionPane.INFORMATION_MESSAGE);
      return;
    }

    final SupabaseCommunityWarningDataAccessObject communityWarnings;
    final CommunityWarningsView warnings;
    try {
      communityWarnings = communityWarningStore(session);
      warnings =
          new CommunityWarningsView(
              movieId,
              session.getUserId(),
              communityWarnings,
              null,
              (id, start, end, description, severity) -> {
                communityWarnings.saveAccuracyReview(id, start, end, description, severity);
                timelineSubmissionRefresh.accept(movieId);
              },
              communityDrafts);
      warnings.setReturnToMovieAction(
          () -> viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME));
      warnings.setLikeAction(communityWarnings::likeWarning);
      warnings.setDeleteActions(
          communityWarnings::ownsWarning,
          id -> {
            final boolean deleted = communityWarnings.deleteOwnWarning(id);
            if (deleted) {
              timelineSubmissionRefresh.accept(movieId);
            }
            return deleted;
          });
    } catch (RuntimeException exception) {
      JOptionPane.showMessageDialog(
          cardPanel,
          "Reports could not be loaded. Please try again.",
          "Trigger reports",
          JOptionPane.ERROR_MESSAGE);
      return;
    }

    warnings.setSubmitWarning(new SubmitWarningInteractor(communityWarnings, warnings));
    warnings.setSuccessfulSubmissionAction(
        () -> {
          timelineSubmissionRefresh.accept(movieId);
          viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME);
        });
    warnings.setCancelSubmissionAction(
        () -> viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME));

    final JButton back = new JButton("Back to movie details");
    UiTheme.flatButton(back, Color.WHITE, UiTheme.NAVY_LIGHT);

    back.addActionListener(
        event -> {
          if (warnings.confirmLeaving()) {
            viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME);
          }
        });

    communityCard.removeAll();
    // Same navy top bar as the other screens; the button returns to the movie.
    communityCard.add(new TopBar("Trigger Warning", back), BorderLayout.NORTH);
    communityCard.add(warnings, BorderLayout.CENTER);

    activeCommunityWarnings = warnings;

    viewSwitcher.switchTo(COMMUNITY_VIEW);

    communityCard.revalidate();
    communityCard.repaint();

    if (openSubmitForm) {
      warnings.openSubmitForm();
    } else if (warningId != null) {
      warnings.openReviewForm(warningId);
    }
  }

  /** Installs movie search, metadata, timeline, saving, and session-reset callbacks. */
  public AppBuilder addSearchMovieUseCase() {

    final MovieApiFactory movies = MovieApiFactory.fromConfiguration();

    final MovieFeature feature = new MovieFeature(movies);

    final MovieMetadataPanel movieDetails =
        feature.install(
            cardPanel,
            searchMovieView,
            searchMovieViewModel,
            profileOverviewView,
            viewSwitcher,
            savedMovies(),
            profileOverviewViewModel);

    cardPanel.add(communityCard, COMMUNITY_VIEW);

    movieDetails.setReportActions(id -> showCommunityWarnings(id, true), null);
    movieDetails.setAnalyzeAction(
        (id, title) -> {
          analyzeView.setMovie(id, title);
          viewSwitcher.switchTo(AnalyzeViewModel.VIEW_NAME);
        });

    final SupabaseTriggerProfileDataAccessObject triggerProfiles =
        new SupabaseTriggerProfileDataAccessObject(
            supabaseHttpClient,
            supabaseAuthDataAccessObject,
            supabaseChangePasswordDataAccessObject());
    final TimelineViewModel timelineViewModel = new TimelineViewModel();
    final TimelinePresenter timelinePresenter = new TimelinePresenter(timelineViewModel);
    final SupabaseTimelineDataAccess timelineDataAccess =
        new SupabaseTimelineDataAccess(
            new SupabaseHttpClient(SupabaseConfig.SUPABASE_URL, SupabaseConfig.SUPABASE_KEY),
            new RuleBasedTriggerCategoryMapper(triggerProfiles.getAvailableTriggerCategories()),
            movies.detailsSource(),
            this::timelineAccessToken,
            supabaseAuthDataAccessObject::getCurrentUserId);
    final ViewTimelineInteractor timelineInteractor =
        new ViewTimelineInteractor(
            timelineDataAccess,
            new TriggerPreferencesAdapter(triggerProfiles),
            new SmartWarningConsolidator(),
            timelinePresenter);
    final WarningDetailsViewModel detailsViewModel = new WarningDetailsViewModel();
    final WarningDetailsPresenter detailsPresenter = new WarningDetailsPresenter(detailsViewModel);
    final ViewWarningDetailsInteractor detailsInteractor =
        new ViewWarningDetailsInteractor(timelineDataAccess, detailsPresenter);
    final TriggerTimelinePanel timelinePanel =
        new TriggerTimelinePanel(timelineViewModel, new TimelineController(timelineInteractor));
    final ReviewWarningInteractor reviewInteractor =
        new ReviewWarningInteractor(
            timelineDataAccess,
            new ReviewWarningOutputBoundary() {
              @Override
              public void presentSuccess() {
                final var selectedConsolidated = detailsViewModel.getState().getWarning();
                ForkJoinPool.commonPool()
                    .execute(
                        () -> {
                          final String mediaId = timelineViewModel.getState().getMediaId();
                          timelineDataAccess.markTimelineOutOfDate(mediaId);
                          timelinePanel.showTimeline(
                              mediaId, supabaseAuthDataAccessObject.getCurrentUsername());
                          if (selectedConsolidated != null) {
                            detailsInteractor.openDetails(selectedConsolidated.getId());
                          }
                        });
              }

              @Override
              public void presentFailure(String message) {
                throw new IllegalArgumentException(message);
              }
            });
    final AccuracyReviewAction submitReview =
        (warningId, startTime, endTime, description, severity) ->
            reviewInteractor.review(
                new ReviewWarningInputData(
                    warningId,
                    supabaseAuthDataAccessObject.getCurrentUserId(),
                    startTime == null ? null : entity.review.TimingReview.valueOf(startTime.name()),
                    endTime == null ? null : entity.review.TimingReview.valueOf(endTime.name()),
                    description == null
                        ? null
                        : entity.review.AccuracyReview.valueOf(description.name()),
                    severity == null
                        ? null
                        : entity.review.AccuracyReview.valueOf(severity.name())));
    final WarningDetailsPage detailsPage =
        new WarningDetailsPage(
            detailsViewModel,
            () -> supabaseAuthDataAccessObject.getCurrentUserId() != null,
            supabaseAuthDataAccessObject::getCurrentUserId,
            submitReview,
            () -> viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME));
    detailsPage.setReportDetailsAction(
        warningId ->
            showCommunityWarnings(timelineViewModel.getState().getMediaId(), false, warningId));
    cardPanel.add(detailsPage, WarningDetailsViewModel.VIEW_NAME);
    timelinePanel.setWarningDetailsController(
        new WarningDetailsController(detailsInteractor),
        detailsViewModel,
        () -> {
          detailsPage.showDetails();
          viewSwitcher.switchTo(WarningDetailsViewModel.VIEW_NAME);
        });
    movieDetails.setTriggerTimelinePanel(
        timelinePanel, supabaseAuthDataAccessObject::getCurrentUsername);
    timelineSubmissionRefresh =
        mediaId ->
            ForkJoinPool.commonPool()
                .execute(
                    () -> {
                      try {
                        timelineDataAccess.markTimelineOutOfDate(mediaId);
                      } catch (RuntimeException ignored) {
                        // An unavailable optional cache must not prevent reloading shared reports.
                      }
                      timelinePanel.showTimeline(
                          mediaId, supabaseAuthDataAccessObject.getCurrentUsername());
                      timelinePanel.showAllWarnings();
                    });

    if (searchSessionObserver == null) {

      supabaseSignupDataAccessObject();

      searchSessionObserver =
          new ViewManagerModelListener() {

            private String lastUsername = supabaseAuthDataAccessObject.getCurrentUsername();

            @Override
            public void viewChanged() {

              final String username = supabaseAuthDataAccessObject.getCurrentUsername();

              if (!Objects.equals(lastUsername, username)) {
                lastUsername = username;
                searchMovieView.resetSearch();
              }
            }
          };

      viewManagerModel.addListener(searchSessionObserver);
    }

    return this;
  }

  /** Returns the current unexpired token for timeline requests. */
  private String timelineAccessToken() {
    final SupabaseSession active = supabaseAuthDataAccessObject.getCurrentSession();
    return active == null || !active.getExpiresAt().isAfter(java.time.Instant.now())
        ? null
        : active.getAccessToken();
  }

  /** Returns the composed card panel after selecting and announcing the login card. */
  public JPanel buildContent() {
    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
    return cardPanel;
  }

  /** Connects profile presentation to the active account, picture store, and saved-movie port. */
  public AppBuilder addProfileOverviewUseCase() {

    supabaseSignupDataAccessObject();

    final ProfileOverviewPresenter presenter =
        new ProfileOverviewPresenter(profileOverviewViewModel, viewSwitcher);

    final TriggerProfileDataAccessInterface triggerProfileDataAccess =
        new SupabaseTriggerProfileDataAccessObject(
            supabaseHttpClient,
            supabaseAuthDataAccessObject,
            supabaseChangePasswordDataAccessObject());

    // "My warnings & reviews": the warnings this account added and the reviews it gave.
    final CommunityActivitySummaries communityActivity =
        new CommunityActivitySummaries(
            () -> {
              final SupabaseSession session = supabaseAuthDataAccessObject.getCurrentSession();
              return session == null ? null : communityWarningStore(session);
            },
            username -> savedMovies().getSavedMovies(username));

    final LoggedInUserProfileDataAccessObject profileData =
        new LoggedInUserProfileDataAccessObject(
            supabaseAuthDataAccessObject,
            triggerProfileDataAccess,
            new InMemoryProfileDataAccessObject(null, List.of(), List.of(), List.of()),
            profilePictures,
            communityActivity::forUser);

    final OverviewInteractor interactor =
        new OverviewInteractor(
            new SavedMoviesProfileDataAccessObject(profileData, savedMovies()), presenter);

    final ProfileOverviewController controller = new ProfileOverviewController(interactor);

    profileOverviewController = controller;

    profileOverviewView.setProfileOverviewController(controller);
    searchMovieView.setProfileOverviewController(controller);

    profileOverviewView.addComponentListener(
        new java.awt.event.ComponentAdapter() {
          @Override
          public void componentShown(java.awt.event.ComponentEvent event) {

            if (profileOverviewView.isVisible()) {
              controller.execute();
            }
          }
        });

    return this;
  }

  private SavedMoviesDataAccessInterface savedMovies() {

    if (savedMovies == null) {
      supabaseSignupDataAccessObject();

      savedMovies =
          new SupabaseSavedMoviesDataAccessObject(
              supabaseHttpClient,
              supabaseAuthDataAccessObject::getCurrentUsername,
              this::movieSession);
    }

    return savedMovies;
  }

  /**
   * Supplies the movie port with one authenticated owner and its actual token lifetime.
   *
   * <ul>
   *   <li>Input: a saved-movie operation requests the current account session.
   *   <li>Action: captures the existing Auth session once and adapts its immutable fields.
   *   <li>Output: cloud storage receives a matching UUID/token or a signed-out null.
   * </ul>
   *
   * <p>SOLID: ISP exposes only the session fields movies need. Pattern: Adapter.
   *
   * @return captured movie session, or null when signed out
   */
  private MovieSessionSource.Session movieSession() {
    final SupabaseSession session = supabaseAuthDataAccessObject.getCurrentSession();
    return session == null
        ? null
        : new MovieSessionSource.Session(
            session.getUsername(), java.util.UUID.fromString(session.getUserId()),
            session.getAccessToken(), session.getExpiresAt());
  }

  /**
   * Keeps an open warning screen bound to the account that opened it.
   *
   * <ul>
   *   <li>Input: the community adapter requests a token for its captured owner UUID.
   *   <li>Action: rejects sign-out, account changes, and expired credentials.
   *   <li>Output: the original owner's token reaches its request, or the request fails.
   * </ul>
   *
   * <p>SOLID: SRP keeps session selection in composition. Pattern: Adapter callback.
   *
   * @param ownerId account that opened the community screen
   * @return that account's active bearer token
   */
  private String communityAccessToken(String ownerId) {
    final SupabaseSession active = supabaseAuthDataAccessObject.getCurrentSession();
    if (active == null
        || !ownerId.equals(active.getUserId())
        || !active.getExpiresAt().isAfter(java.time.Instant.now())) {
      throw new IllegalStateException("Your session has changed or expired. Sign in again.");
    }
    return active.getAccessToken();
  }

  private SupabaseCommunityWarningDataAccessObject communityWarningStore(SupabaseSession session) {
    return new SupabaseCommunityWarningDataAccessObject(
        java.net.URI.create(SupabaseConfig.SUPABASE_URL),
        SupabaseConfig.SUPABASE_KEY,
        java.util.UUID.fromString(session.getUserId()),
        () -> communityAccessToken(session.getUserId()));
  }

  private void showComingSoon(String screenName) {
    JOptionPane.showMessageDialog(
        cardPanel,
        "The " + screenName + " screen is not connected yet.",
        "Coming soon",
        JOptionPane.INFORMATION_MESSAGE);
  }

  /** Creates the subtitle Analyze card and its return-to-search action. */
  public AppBuilder addAnalyzeView() {
    analyzeViewModel = new AnalyzeViewModel();
    analyzeView = new AnalyzeView(analyzeViewModel);

    analyzeView.setBackAction(() -> viewSwitcher.switchTo(SearchMovieViewModel.VIEW_NAME));

    cardPanel.add(analyzeView, AnalyzeViewModel.VIEW_NAME);

    return this;
  }

  /** Connects subtitle loading and keyword detection to the existing selected-preference port. */
  public AppBuilder addAnalyzeUseCase() {
    if (triggerProfileDataAccess == null) {
      throw new IllegalStateException(
          "Call addEditTriggerProfileUseCase() before addAnalyzeUseCase().");
    }

    final AnalyzePresenter presenter = new AnalyzePresenter(analyzeViewModel);

    final AnalyzeInteractor interactor =
        new AnalyzeInteractor(
            new SrtCaptionSource(),
            new KeywordTriggerDetector(
                DefaultLexicon.forCategories(
                    triggerProfileDataAccess.getAvailableTriggerCategories())),
            presenter,
            new CurrentUserSelectedTriggersDataAccessObject(triggerProfileDataAccess),
            analysisResults);

    analyzeView.setAnalyzeController(
        new AnalyzeController(
            input -> {
              try {
                interactor.execute(input);
              } catch (RuntimeException exception) {
                presenter.prepareFailView(
                    "Could not load your trigger preferences. Please try again.");
              }
            }));

    supabaseSignupDataAccessObject();
    final SaveDetectionsInteractor saveDetections =
        new SaveDetectionsInteractor(
            analysisResults,
            new SupabaseDetectionWarningDataAccessObject(
                supabaseAuthDataAccessObject,
                java.net.URI.create(SupabaseConfig.SUPABASE_URL),
                SupabaseConfig.SUPABASE_KEY,
                () -> {
                  final SupabaseSession session = supabaseAuthDataAccessObject.getCurrentSession();
                  if (session == null) {
                    throw new IllegalStateException("Sign in again.");
                  }
                  return communityAccessToken(session.getUserId());
                }),
            new SaveDetectionsPresenter(analyzeViewModel));
    analyzeView.setSaveDetectionsController(new SaveDetectionsController(saveDetections));

    return this;
  }

  /** Creates the application frame with the existing view-change and unsaved-draft guards. */
  public JFrame build() {
    final JFrame application = new JFrame("Trigger Warning");
    application.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    application.addWindowListener(
        new WindowAdapter() {
          @Override
          public void windowClosing(WindowEvent event) {
            boolean canClose =
                !COMMUNITY_VIEW.equals(viewManagerModel.getCurrentViewName())
                    || activeCommunityWarnings == null
                    || activeCommunityWarnings.confirmLeaving();
            application.setDefaultCloseOperation(
                canClose ? WindowConstants.EXIT_ON_CLOSE : WindowConstants.DO_NOTHING_ON_CLOSE);
          }
        });
    application.add(cardPanel);

    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();

    return application;
  }

  /** Creates the account-settings card and attaches its existing login navigation. */
  public AppBuilder addEditTriggerProfileView() {

    editTriggerProfileViewModel = new EditTriggerProfileViewModel();

    editTriggerProfileView = new EditTriggerProfileView(editTriggerProfileViewModel);
    // Plain names only, so the view never depends on the detection package.
    editTriggerProfileView.setAutoDetectedCategoryNames(
        DefaultLexicon.forCategories(TriggerCategoryCatalog.all()).keySet().stream()
            .map(TriggerCategory::getName)
            .collect(Collectors.toSet()));

    editTriggerProfileView.setLoginController(loginController);

    cardPanel.add(editTriggerProfileView, EditTriggerProfileViewModel.VIEW_NAME);

    return this;
  }

  /** Connects settings inputs to authenticated profile storage and profile refresh presentation. */
  public AppBuilder addEditTriggerProfileUseCase() {

    supabaseSignupDataAccessObject();

    final EditTriggerProfileOutputBoundary presenter =
        new EditTriggerProfilePresenter(
            editTriggerProfileViewModel, viewSwitcher, () -> profileOverviewController.execute());

    final TriggerProfileDataAccessInterface profileDataAccess =
        new ProfilePictureSavingTriggerProfileDataAccessObject(
            new SupabaseTriggerProfileDataAccessObject(
                supabaseHttpClient,
                supabaseAuthDataAccessObject,
                supabaseChangePasswordDataAccessObject()),
            profilePictures,
            supabaseAuthDataAccessObject::getCurrentUserId);

    triggerProfileDataAccess = profileDataAccess;

    final EditTriggerProfileInputBoundary interactor =
        new EditTriggerProfileInteractor(profileDataAccess, presenter);

    editTriggerProfileController = new EditTriggerProfileController(interactor);

    editTriggerProfileView.setController(editTriggerProfileController);

    editTriggerProfileView.setCancelAction(
        () -> viewSwitcher.switchTo(ProfileOverviewViewModel.VIEW_NAME));

    return this;
  }
}
