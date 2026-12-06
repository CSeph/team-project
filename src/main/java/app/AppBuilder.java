package app;

import data_access.account.SupabaseSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.trigger_warning.SupabaseCommunityWarningDataAccessObject;
import interface_adapter.movie_api.MovieSessionSource;
import data_access.profile.InMemoryProfileDataAccessObject;
import data_access.profile.LocalProfilePictureStore;
import data_access.profile.LoggedInUserProfileDataAccessObject;
import data_access.profile.ProfilePictureSavingTriggerProfileDataAccessObject;
import data_access.profile.SavedMoviesProfileDataAccessObject;
import data_access.SrtCaptionSource;
import data_access.profile.CurrentUserSelectedTriggersDataAccessObject;
import data_access.account.TriggerPreferencesAdapter;
import data_access.timeline.RuleBasedTriggerCategoryMapper;
import data_access.timeline.SupabaseTimelineDataAccess;
import data_access.supabase.*;

import detection.DefaultLexicon;
import detection.KeywordTriggerDetector;

import entity.account.UserFactory;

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
import use_case.mainpage_overview.OverviewInteractor;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.analyze.AnalyzeInteractor;
import use_case.submit_warning.SubmitWarningInteractor;
import use_case.review_warning.ReviewWarningInputData;
import use_case.review_warning.ReviewWarningInteractor;
import use_case.review_warning.ReviewWarningOutputBoundary;
import use_case.timeline.SmartWarningConsolidator;
import use_case.timeline.ViewTimelineInteractor;
import use_case.timeline.ViewWarningDetailsInteractor;

import view.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;

public class AppBuilder {

    private static final String COMMUNITY_VIEW = "community warnings";

    private CommunityWarningsView activeCommunityWarnings;
    private java.util.function.Consumer<String> timelineSubmissionRefresh = mediaId -> { };
    private final JPanel communityCard = new JPanel(new BorderLayout());

    private final CommunityWarningsView.Drafts communityDrafts = new CommunityWarningsView.Drafts(
            Path.of(System.getProperty("user.home"), ".trigger-warnings", "drafts"));
    private final JPanel cardPanel = new JPanel();
    private final CardLayout cardLayout = new CardLayout();

    final UserFactory userFactory = new UserFactory();

    final ViewManagerModel viewManagerModel = new ViewManagerModel();

    ViewManager viewManager =
            new ViewManager(cardPanel, cardLayout, viewManagerModel);

    // Local user storage used by existing logout and Analyze components.
    final FileUserDataAccessObject userDataAccessObject =
            new FileUserDataAccessObject("users.csv", userFactory);

    // Shared Supabase components.
    private SupabaseHttpClient supabaseHttpClient;
    private SupabaseAuthDataAccessObject supabaseAuthDataAccessObject;
    private SupabaseProfileDataAccessObject supabaseProfileDataAccessObject;
    private SupabaseSignupUserDataAccessObject supabaseSignupDataAccessObject;
    private SupabaseChangePasswordUserDataAccessObject
            supabaseChangePasswordDataAccessObject;
    private TriggerProfileDataAccessInterface triggerProfileDataAccess;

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

    private final ViewSwitcher viewSwitcher =
            new ViewManagerSwitcher(viewManagerModel);

    private EditTriggerProfileViewModel editTriggerProfileViewModel;
    private EditTriggerProfileView editTriggerProfileView;
    private EditTriggerProfileController editTriggerProfileController;

    private AnalyzeViewModel analyzeViewModel;
    private AnalyzeView analyzeView;

    private MovieApiFactory movieApi;

    private SavedMoviesDataAccessInterface savedMovies;
    private boolean savedMoviesConnected;

    private java.util.function.Consumer<String> savedMoviesUnavailableAction =
            action -> JOptionPane.showMessageDialog(
                    cardPanel,
                    action + " has not been connected yet.",
                    "Coming soon",
                    JOptionPane.INFORMATION_MESSAGE);

    private ViewManagerModelListener searchSessionObserver;

    public AppBuilder() {
        cardPanel.setLayout(cardLayout);
    }

    AppBuilder(MovieApiFactory movies) {
        this();
        movieApi = Objects.requireNonNull(movies);
    }

    AppBuilder(
            MovieApiFactory movies,
            java.util.function.Consumer<String> unavailableAction) {

        this(movies);
        savedMoviesUnavailableAction =
                Objects.requireNonNull(unavailableAction);
    }

    public AppBuilder withSavedMovies(SavedMoviesDataAccessInterface store) {
        savedMovies = Objects.requireNonNull(store);
        savedMoviesConnected = true;
        return this;
    }

    private SupabaseSignupUserDataAccessObject
    supabaseSignupDataAccessObject() {

        if (supabaseSignupDataAccessObject == null) {

            if (!SupabaseConfig.isConfigured()) {
                throw new IllegalStateException(
                        "Supabase environment variables are not configured.");
            }

            supabaseHttpClient = new SupabaseHttpClient(
                    SupabaseConfig.SUPABASE_URL,
                    SupabaseConfig.SUPABASE_KEY);

            supabaseAuthDataAccessObject =
                    new SupabaseAuthDataAccessObject(supabaseHttpClient);

            supabaseProfileDataAccessObject =
                    new SupabaseProfileDataAccessObject(
                            supabaseHttpClient,
                            supabaseAuthDataAccessObject);

            supabaseSignupDataAccessObject =
                    new SupabaseSignupUserDataAccessObject(
                            supabaseAuthDataAccessObject,
                            supabaseProfileDataAccessObject);
        }

        return supabaseSignupDataAccessObject;
    }

    private SupabaseChangePasswordUserDataAccessObject
    supabaseChangePasswordDataAccessObject() {

        supabaseSignupDataAccessObject();

        if (supabaseChangePasswordDataAccessObject == null) {
            supabaseChangePasswordDataAccessObject =
                    new SupabaseChangePasswordUserDataAccessObject(
                            supabaseAuthDataAccessObject,
                            supabaseHttpClient);
        }

        return supabaseChangePasswordDataAccessObject;
    }

    public AppBuilder addSignupView() {
        signupViewModel = new SignupViewModel();
        signupView = new SignupView(signupViewModel);
        cardPanel.add(signupView, SignupViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addLoginView() {
        loginViewModel = new LoginViewModel();
        loginView = new LoginView(loginViewModel);
        cardPanel.add(loginView, LoginViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addLoggedInView() {
        loggedInViewModel = new LoggedInViewModel();
        loggedInView = new LoggedInView(loggedInViewModel);
        cardPanel.add(loggedInView, LoggedInViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addSignupUseCase() {

        final SignupOutputBoundary output =
                new SignupPresenter(
                        viewManagerModel,
                        signupViewModel,
                        loginViewModel);

        final SignupInputBoundary interactor =
                new SignupInteractor(
                        supabaseSignupDataAccessObject(),
                        output);

        final SignupController controller =
                new SignupController(interactor);

        signupView.setSignupController(controller);

        return this;
    }

    public AppBuilder addLoginUseCase() {

        supabaseSignupDataAccessObject();

        final SupabaseLoginUserDataAccessObject loginDataAccess =
                new SupabaseLoginUserDataAccessObject(
                        supabaseAuthDataAccessObject);

        final LoginOutputBoundary output =
                new LoginPresenter(
                        viewManagerModel,
                        loggedInViewModel,
                        loginViewModel);

        final LoginInputBoundary interactor =
                new LoginInteractor(loginDataAccess, output);

        loginController = new LoginController(interactor);

        loginView.setLoginController(loginController);
        signupView.setLoginController(loginController);

        return this;
    }

    public AppBuilder addChangePasswordUseCase() {

        supabaseSignupDataAccessObject();

        final SupabaseChangePasswordUserDataAccessObject passwordDataAccess =
                supabaseChangePasswordDataAccessObject();

        final ChangePasswordOutputBoundary output =
                new ChangePasswordPresenter(loggedInViewModel);

        final ChangePasswordInputBoundary interactor =
                new ChangePasswordInteractor(passwordDataAccess, output);

        final ChangePasswordController controller =
                new ChangePasswordController(interactor);

        loggedInView.setChangePasswordController(controller);

        return this;
    }

    public AppBuilder addLogoutUseCase() {

        supabaseSignupDataAccessObject();

        final LogoutOutputBoundary output =
                new LogoutPresenter(
                        viewManagerModel,
                        loggedInViewModel,
                        loginViewModel,
                        loginView,
                        profileOverviewViewModel);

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
                                } finally {
                                    userDataAccessObject.logout();
                                }
                            }
                        },
                        output);

        final LogoutController controller =
                new LogoutController(interactor);

        profileOverviewView.setLogoutController(controller);

        return this;
    }

    public AppBuilder addSearchMovieView() {
        searchMovieViewModel = new SearchMovieViewModel();
        searchMovieView = new SearchMovieView(searchMovieViewModel);

        searchMovieView.setMovieSelectedAction(
                movieId -> showComingSoon("Movie Details (Toby)"));

        searchMovieView.setUploadAction(
                () -> viewSwitcher.switchTo(AnalyzeViewModel.VIEW_NAME));

        cardPanel.add(searchMovieView, SearchMovieViewModel.VIEW_NAME);

        return this;
    }

    public AppBuilder addProfileOverviewView() {
        profileOverviewViewModel = new ProfileOverviewViewModel();
        profileOverviewView = new ProfileOverviewView(profileOverviewViewModel);

        profileOverviewView.setMovieSelectedAction(
                movieId -> showComingSoon("Movie Details (Toby)"));

        profileOverviewView.setManagePreferencesAction(
                () -> editTriggerProfileController.loadPreferences());

        cardPanel.add(
                profileOverviewView,
                ProfileOverviewViewModel.VIEW_NAME);

        return this;
    }


    private void showCommunityWarnings(String movieId, boolean openSubmitForm) {

        supabaseSignupDataAccessObject();

        final SupabaseSession session = supabaseAuthDataAccessObject.getCurrentSession();
        if (session == null) {
            JOptionPane.showMessageDialog(cardPanel, "Sign in to add a trigger report.",
                    "Trigger reports", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final SupabaseCommunityWarningDataAccessObject communityWarnings;
        final CommunityWarningsView warnings;
        try {
            communityWarnings = new SupabaseCommunityWarningDataAccessObject(
                    java.net.URI.create(SupabaseConfig.SUPABASE_URL),
                    SupabaseConfig.SUPABASE_KEY,
                    java.util.UUID.fromString(session.getUserId()),
                    () -> communityAccessToken(session.getUserId()));
            warnings = new CommunityWarningsView(movieId, session.getUserId(),
                    communityWarnings, communityDrafts);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(cardPanel,
                    "Reports could not be loaded. Please try again.",
                    "Trigger reports", JOptionPane.ERROR_MESSAGE);
            return;
        }

        warnings.setSubmitWarning(
                new SubmitWarningInteractor(communityWarnings, warnings));
        warnings.setSuccessfulSubmissionAction(
                () -> {
                    timelineSubmissionRefresh.accept(movieId);
                    viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME);
                });
        warnings.setCancelSubmissionAction(
                () -> viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME));

        final JButton back = new JButton("Back to movie details");

        back.addActionListener(event -> {
            if (warnings.confirmLeaving()) {
                viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME);
            }
        });

        final JPanel navigation =
                new JPanel(new FlowLayout(FlowLayout.LEADING));

        navigation.add(back);

        communityCard.removeAll();
        communityCard.add(navigation, BorderLayout.NORTH);
        communityCard.add(warnings, BorderLayout.CENTER);

        activeCommunityWarnings = warnings;

        viewSwitcher.switchTo(COMMUNITY_VIEW);

        communityCard.revalidate();
        communityCard.repaint();

        if (openSubmitForm) {
            warnings.openSubmitForm();
        }
    }


    public AppBuilder addSearchMovieUseCase() {

        final MovieApiFactory movies = movieApi == null
                ? MovieApiFactory.fromConfiguration()
                : movieApi;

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

        movieDetails.setReportActions(
                id -> showCommunityWarnings(id, true),
                null);

        final SupabaseTriggerProfileDataAccessObject triggerProfiles =
                new SupabaseTriggerProfileDataAccessObject(
                        supabaseHttpClient,
                        supabaseAuthDataAccessObject,
                        supabaseChangePasswordDataAccessObject());
        final TimelineViewModel timelineViewModel = new TimelineViewModel();
        final TimelinePresenter timelinePresenter = new TimelinePresenter(timelineViewModel);
        final SupabaseTimelineDataAccess timelineDataAccess =
                new SupabaseTimelineDataAccess(
                        SupabaseConfig.SUPABASE_URL,
                        SupabaseConfig.SUPABASE_KEY,
                        new RuleBasedTriggerCategoryMapper(
                                triggerProfiles.getAvailableTriggerCategories()),
                        this::timelineAccessToken,
                        supabaseAuthDataAccessObject::getCurrentUserId);
        final ViewTimelineInteractor timelineInteractor =
                new ViewTimelineInteractor(
                        timelineDataAccess,
                        new TriggerPreferencesAdapter(triggerProfiles),
                        new SmartWarningConsolidator(),
                        timelinePresenter);
        final WarningDetailsViewModel detailsViewModel = new WarningDetailsViewModel();
        final WarningDetailsPresenter detailsPresenter =
                new WarningDetailsPresenter(detailsViewModel);
        final ViewWarningDetailsInteractor detailsInteractor =
                new ViewWarningDetailsInteractor(timelineDataAccess, detailsPresenter);
        final TriggerTimelinePanel timelinePanel =
                new TriggerTimelinePanel(
                        timelineViewModel, new TimelineController(timelineInteractor));
        final ReviewWarningInteractor reviewInteractor =
                new ReviewWarningInteractor(
                        timelineDataAccess,
                        new ReviewWarningOutputBoundary() {
                            @Override
                            public void presentSuccess() {
                                JOptionPane.showMessageDialog(
                                        movieDetails,
                                        "Your review of this report was saved.",
                                        "Review submitted",
                                        JOptionPane.INFORMATION_MESSAGE);
                                final var selectedConsolidated =
                                        detailsViewModel.getState().getWarning();
                                ForkJoinPool.commonPool()
                                        .execute(
                                                () -> {
                                                    timelinePanel.showTimeline(
                                                            timelineViewModel.getState().getMediaId(),
                                                            supabaseAuthDataAccessObject
                                                                    .getCurrentUsername());
                                                    if (selectedConsolidated != null) {
                                                        detailsInteractor.openDetails(
                                                                selectedConsolidated.getId());
                                                    }
                                                });
                            }

                            @Override
                            public void presentFailure(String message) {
                                JOptionPane.showMessageDialog(
                                        movieDetails,
                                        message,
                                        "Review not submitted",
                                        JOptionPane.ERROR_MESSAGE);
                            }
                        });
        timelinePanel.setWarningDetailsController(
                new WarningDetailsController(detailsInteractor), detailsViewModel);
        timelinePanel.setIndividualReportReview(
                () -> supabaseAuthDataAccessObject.getCurrentUserId() != null,
                (warningId, startTime, endTime, description, severity) ->
                        reviewInteractor.review(
                                new ReviewWarningInputData(
                                        warningId,
                                        supabaseAuthDataAccessObject.getCurrentUserId(),
                                        startTime == null
                                                ? null
                                                : entity.review.TimingReview.valueOf(
                                                        startTime.name()),
                                        endTime == null
                                                ? null
                                                : entity.review.TimingReview.valueOf(
                                                        endTime.name()),
                                        description == null
                                                ? null
                                                : entity.review.AccuracyReview.valueOf(
                                                        description.name()),
                                        severity == null
                                                ? null
                                                : entity.review.AccuracyReview.valueOf(
                                                        severity.name()))));
        movieDetails.setTriggerTimelinePanel(
                timelinePanel,
                supabaseAuthDataAccessObject::getCurrentUsername);
        timelineSubmissionRefresh =
                mediaId -> ForkJoinPool.commonPool().execute(
                        () -> {
                            try {
                                timelineDataAccess.markTimelineOutOfDate(mediaId);
                            } finally {
                                timelinePanel.showTimeline(
                                        mediaId,
                                        supabaseAuthDataAccessObject.getCurrentUsername());
                                timelinePanel.showAllWarnings();
                            }
                        });

        if (searchSessionObserver == null) {

            supabaseSignupDataAccessObject();

            searchSessionObserver =
                    new ViewManagerModelListener() {

                        private String lastUsername =
                                supabaseAuthDataAccessObject.getCurrentUsername();

                        @Override
                        public void viewChanged() {

                            final String username =
                                    supabaseAuthDataAccessObject.getCurrentUsername();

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

    public JPanel buildContent() {
        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
        return cardPanel;
    }

    public AppBuilder addProfileOverviewUseCase() {

        supabaseSignupDataAccessObject();

        final ProfileOverviewPresenter presenter =
                new ProfileOverviewPresenter(
                        profileOverviewViewModel,
                        viewSwitcher);

        final TriggerProfileDataAccessInterface triggerProfileDataAccess =
                new SupabaseTriggerProfileDataAccessObject(
                        supabaseHttpClient,
                        supabaseAuthDataAccessObject,
                        supabaseChangePasswordDataAccessObject());

        final LoggedInUserProfileDataAccessObject profileData =
                new LoggedInUserProfileDataAccessObject(
                        supabaseAuthDataAccessObject,
                        triggerProfileDataAccess,
                        InMemoryProfileDataAccessObject.withSampleUser(),
                        profilePictures);

        final OverviewInteractor interactor =
                new OverviewInteractor(
                        new SavedMoviesProfileDataAccessObject(
                                profileData,
                                savedMovies()),
                        presenter);

        final ProfileOverviewController controller =
                new ProfileOverviewController(interactor);

        profileOverviewController = controller;

        profileOverviewView.setProfileOverviewController(controller);
        searchMovieView.setProfileOverviewController(controller);

        profileOverviewView.addComponentListener(
                new java.awt.event.ComponentAdapter() {
                    @Override
                    public void componentShown(
                            java.awt.event.ComponentEvent event) {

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

            savedMovies = new SupabaseSavedMoviesDataAccessObject(
                    supabaseHttpClient,
                    supabaseAuthDataAccessObject::getCurrentUsername,
                    this::movieSession);
        }

        return savedMovies;
    }

    /**
     * Supplies the movie port with one authenticated owner and its actual token lifetime.
     * <ul>
     *   <li>Input: a saved-movie operation requests the current account session.</li>
     *   <li>Action: captures the existing Auth session once and adapts its immutable fields.</li>
     *   <li>Output: cloud storage receives a matching UUID/token or a signed-out null.</li>
     * </ul>
     *
     * <p>SOLID: ISP exposes only the session fields movies need. Pattern: Adapter.</p>
     *
     * @return captured movie session, or null when signed out
     */
    private MovieSessionSource.Session movieSession() {
        final SupabaseSession session = supabaseAuthDataAccessObject.getCurrentSession();
        return session == null ? null : new MovieSessionSource.Session(
                session.getUsername(), java.util.UUID.fromString(session.getUserId()),
                session.getAccessToken(), session.getExpiresAt());
    }

    /**
     * Keeps an open warning screen bound to the account that opened it.
     * <ul>
     *   <li>Input: the community adapter requests a token for its captured owner UUID.</li>
     *   <li>Action: rejects sign-out, account changes, and expired credentials.</li>
     *   <li>Output: the original owner's token reaches its request, or the request fails.</li>
     * </ul>
     *
     * <p>SOLID: SRP keeps session selection in composition. Pattern: Adapter callback.</p>
     *
     * @param ownerId account that opened the community screen
     * @return that account's active bearer token
     */
    private String communityAccessToken(String ownerId) {
        final SupabaseSession active = supabaseAuthDataAccessObject.getCurrentSession();
        if (active == null || !ownerId.equals(active.getUserId())
                || !active.getExpiresAt().isAfter(java.time.Instant.now())) {
            throw new IllegalStateException("Your session has changed or expired. Sign in again.");
        }
        return active.getAccessToken();
    }

    /** Returns the current unexpired token for timeline requests. */
    private String timelineAccessToken() {
        final SupabaseSession active = supabaseAuthDataAccessObject.getCurrentSession();
        return active == null || !active.getExpiresAt().isAfter(java.time.Instant.now())
                ? null
                : active.getAccessToken();
    }

    private void showComingSoon(String screenName) {
        JOptionPane.showMessageDialog(
                cardPanel,
                "The " + screenName + " screen is not connected yet.",
                "Coming soon",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public AppBuilder addAnalyzeView() {
        analyzeViewModel = new AnalyzeViewModel();
        analyzeView = new AnalyzeView(analyzeViewModel);

        analyzeView.setBackAction(
                () -> viewSwitcher.switchTo(SearchMovieViewModel.VIEW_NAME));

        cardPanel.add(analyzeView, AnalyzeViewModel.VIEW_NAME);

        return this;
    }

    public AppBuilder addAnalyzeUseCase() {
        if (triggerProfileDataAccess == null) {
            throw new IllegalStateException(
                    "Call addEditTriggerProfileUseCase() before addAnalyzeUseCase().");
        }

        final AnalyzeInteractor interactor =
                new AnalyzeInteractor(
                        new SrtCaptionSource(),
                        new KeywordTriggerDetector(
                                DefaultLexicon.forCategories(
                                        triggerProfileDataAccess.getAvailableTriggerCategories())),
                        new AnalyzePresenter(analyzeViewModel),
                        new CurrentUserSelectedTriggersDataAccessObject(
                                triggerProfileDataAccess));

        analyzeView.setAnalyzeController(
                new AnalyzeController(interactor));

        return this;
    }

    public JFrame build() {
        final JFrame application = new JFrame("Trigger Warning");
        application.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        application.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                boolean canClose = !COMMUNITY_VIEW.equals(viewManagerModel.getCurrentViewName())
                        || activeCommunityWarnings == null || activeCommunityWarnings.confirmLeaving();
                application.setDefaultCloseOperation(canClose
                        ? WindowConstants.EXIT_ON_CLOSE : WindowConstants.DO_NOTHING_ON_CLOSE);
            }
        });
        application.add(cardPanel);

        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();

        return application;
    }

    public AppBuilder addEditTriggerProfileView() {

        editTriggerProfileViewModel = new EditTriggerProfileViewModel();

        editTriggerProfileView =
                new EditTriggerProfileView(editTriggerProfileViewModel);

        editTriggerProfileView.setLoginController(loginController);

        cardPanel.add(
                editTriggerProfileView,
                EditTriggerProfileViewModel.VIEW_NAME);

        return this;
    }

    public AppBuilder addEditTriggerProfileUseCase() {

        supabaseSignupDataAccessObject();

        final EditTriggerProfileOutputBoundary presenter =
                new EditTriggerProfilePresenter(
                        editTriggerProfileViewModel,
                        viewSwitcher,
                        () -> profileOverviewController.execute());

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
                new EditTriggerProfileInteractor(
                        profileDataAccess,
                        presenter);

        editTriggerProfileController =
                new EditTriggerProfileController(interactor);

        editTriggerProfileView.setController(
                editTriggerProfileController);

        editTriggerProfileView.setCancelAction(
                () -> viewSwitcher.switchTo(
                        ProfileOverviewViewModel.VIEW_NAME));

        return this;
    }
}
