package app;

import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.trigger_warning.FileCommunityWarningDataAccessObject;
import interface_adapter.movie_details.MovieMetadataViewModel;
import entity.TriggerCategory;
import use_case.submit_warning.SubmitWarningInteractor;
import data_access.supabase.*;

import entity.account.UserFactory;

import interface_adapter.ViewManagerModel;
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
import interface_adapter.search_movie.SearchMovieViewModel;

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

import view.*;

import data_access.profile.InMemoryProfileDataAccessObject;
import data_access.profile.LoggedInUserProfileDataAccessObject;
import data_access.profile.SavedMoviesProfileDataAccessObject;

import interface_adapter.navigation.ViewManagerSwitcher;
import interface_adapter.navigation.ViewSwitcher;

import data_access.SrtCaptionSource;
import data_access.profile.CurrentUserSelectedTriggersDataAccessObject;
import detection.DefaultLexicon;
import detection.KeywordTriggerDetector;
import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.AnalyzePresenter;
import interface_adapter.analyze.AnalyzeViewModel;
import use_case.analyze.AnalyzeInteractor;

import interface_adapter.profile_overview.ProfileOverviewController;
import interface_adapter.profile_overview.ProfileOverviewPresenter;
import interface_adapter.profile_overview.ProfileOverviewViewModel;

import use_case.mainpage_overview.OverviewInteractor;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class AppBuilder {
    private static final String COMMUNITY_VIEW = "community warnings";
    private final JPanel communityCard = new JPanel(new BorderLayout());

    private final JPanel cardPanel = new JPanel();
    private final CardLayout cardLayout = new CardLayout();

    final UserFactory userFactory = new UserFactory();

    final ViewManagerModel viewManagerModel = new ViewManagerModel();

    ViewManager viewManager =
            new ViewManager(cardPanel, cardLayout, viewManagerModel);

    // Existing DAO using local file storage.
    final FileUserDataAccessObject userDataAccessObject =
            new FileUserDataAccessObject("users.csv", userFactory);

    // Shared Supabase components.
    private SupabaseHttpClient supabaseHttpClient;
    private SupabaseAuthDataAccessObject supabaseAuthDataAccessObject;
    private SupabaseProfileDataAccessObject supabaseProfileDataAccessObject;
    private SupabaseSignupUserDataAccessObject supabaseSignupDataAccessObject;
    private SupabaseChangePasswordUserDataAccessObject
            supabaseChangePasswordDataAccessObject;

    private ProfileOverviewController profileOverviewController;
    // DAO using local file storage
    private final FileCommunityWarningDataAccessObject communityWarnings =
            new FileCommunityWarningDataAccessObject(
                    Path.of(System.getProperty("user.home"), ".trigger-warnings", "community.tsv"),
                    Stream.concat(userDataAccessObject.getAvailableTriggerCategories().stream(), Stream.of(TriggerCategory.OTHER))
                            .collect(Collectors.toList()));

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

    private AnalyzeViewModel analyzeViewModel;
    private AnalyzeView analyzeView;

    private EditTriggerProfileController editTriggerProfileController;

    private MovieApiFactory movieApi;
    private SavedMoviesDataAccessInterface savedMovies;
    private boolean savedMoviesConnected;

    private java.util.function.Consumer<String> savedMoviesUnavailableAction =
            action -> JOptionPane.showMessageDialog(
                    cardPanel,
                    action + " has not been connected yet.",
                    "Coming soon",
                    JOptionPane.INFORMATION_MESSAGE);

    private interface_adapter.ViewManagerModelListener searchSessionObserver;

    public AppBuilder() {
        cardPanel.setLayout(cardLayout);
    }

    AppBuilder(MovieApiFactory movies) {
        this();
        movieApi = java.util.Objects.requireNonNull(movies);
    }

    AppBuilder(
            MovieApiFactory movies,
            java.util.function.Consumer<String> unavailableAction) {

        this(movies);
        savedMoviesUnavailableAction =
                java.util.Objects.requireNonNull(unavailableAction);
    }

    public AppBuilder withSavedMovies(SavedMoviesDataAccessInterface store) {
        savedMovies = java.util.Objects.requireNonNull(store);
        savedMoviesConnected = true;
        return this;
    }

    /*
     * Initializes the shared Supabase components.
     */
    private SupabaseSignupUserDataAccessObject supabaseSignupDataAccessObject() {

        if (supabaseSignupDataAccessObject == null) {

            if (!SupabaseConfig.isConfigured()) {
                throw new IllegalStateException(
                        "Supabase environment variables are not configured.");
            }

            // Initialize the shared Supabase HTTP client.
            supabaseHttpClient = new SupabaseHttpClient(
                    SupabaseConfig.SUPABASE_URL,
                    SupabaseConfig.SUPABASE_KEY
            );

            // Initialize authentication.
            supabaseAuthDataAccessObject =
                    new SupabaseAuthDataAccessObject(supabaseHttpClient);

            // Initialize profile access.
            supabaseProfileDataAccessObject =
                    new SupabaseProfileDataAccessObject(
                            supabaseHttpClient,
                            supabaseAuthDataAccessObject
                    );

            // Initialize signup.
            supabaseSignupDataAccessObject =
                    new SupabaseSignupUserDataAccessObject(
                            supabaseAuthDataAccessObject,
                            supabaseProfileDataAccessObject
                    );
        }

        return supabaseSignupDataAccessObject;
    }

    /*
     * Initializes and returns the shared password-change DAO.
     */
    private SupabaseChangePasswordUserDataAccessObject
    supabaseChangePasswordDataAccessObject() {

        supabaseSignupDataAccessObject();

        if (supabaseChangePasswordDataAccessObject == null) {
            supabaseChangePasswordDataAccessObject =
                    new SupabaseChangePasswordUserDataAccessObject(
                            supabaseAuthDataAccessObject,
                            supabaseHttpClient
                    );
        }

        return supabaseChangePasswordDataAccessObject;
    }

    /**
     * Supplies movie retrieval and the pending-action presenter for an isolated UI test.
     * <ul>
     *   <li>Input: composition supplies movie ports and an informational-message callback.</li>
     *   <li>Action: delegates construction and retains the parent-owned presenter.</li>
     *   <li>Output: pending collection actions can be observed without a native dialog.</li>
     * </ul>
     *
     * <p>SOLID: DIP injects presentation without changing account behavior. Pattern: Builder.</p>
     *
     * @param movies configured movie-provider ports
     * @param unavailableAction callback receiving the unconnected collection action name
     */
    AppBuilder(MovieApiFactory movies, java.util.function.Consumer<String> unavailableAction) {
        this(movies);
        savedMoviesUnavailableAction = java.util.Objects.requireNonNull(unavailableAction);
    }

    /**
     * Activates collection actions only when composition explicitly supplies ready storage.
     * <ul>
     *   <li>Input: the integrating feature supplies its authenticated saved-movie port.</li>
     *   <li>Action: shares that port between movie details and the profile.</li>
     *   <li>Output: subsequently installed views use connected Save and Remove behavior.</li>
     * </ul>
     *
     * <p>SOLID: DIP selects storage through an interface. Pattern: Builder.</p>
     *
     * @param store ready saved-movie persistence supplied before installing the use cases
     * @return this application builder
     */
    public AppBuilder withSavedMovies(SavedMoviesDataAccessInterface store) {
        savedMovies = java.util.Objects.requireNonNull(store);
        savedMoviesConnected = true;
        return this;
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

        final SignupOutputBoundary signupOutputBoundary =
                new SignupPresenter(
                        viewManagerModel,
                        signupViewModel,
                        loginViewModel);

        final SignupInputBoundary userSignupInteractor =
                new SignupInteractor(
                        supabaseSignupDataAccessObject(),
                        signupOutputBoundary);

        final SignupController controller =
                new SignupController(userSignupInteractor);

        signupView.setSignupController(controller);

        return this;
    }

    public AppBuilder addLoginUseCase() {

        supabaseSignupDataAccessObject();

        final SupabaseLoginUserDataAccessObject loginDataAccessObject =
                new SupabaseLoginUserDataAccessObject(
                        supabaseAuthDataAccessObject);

        final LoginOutputBoundary loginOutputBoundary =
                new LoginPresenter(
                        viewManagerModel,
                        loggedInViewModel,
                        loginViewModel);

        final LoginInputBoundary loginInteractor =
                new LoginInteractor(
                        loginDataAccessObject,
                        loginOutputBoundary);

        loginController = new LoginController(loginInteractor);

        loginView.setLoginController(loginController);
        signupView.setLoginController(loginController);

        return this;
    }

    public AppBuilder addChangePasswordUseCase() {

        supabaseSignupDataAccessObject();

        final SupabaseChangePasswordUserDataAccessObject passwordDataAccess =
                supabaseChangePasswordDataAccessObject();

        final ChangePasswordOutputBoundary changePasswordOutputBoundary =
                new ChangePasswordPresenter(loggedInViewModel);

        final ChangePasswordInputBoundary changePasswordInteractor =
                new ChangePasswordInteractor(
                        passwordDataAccess,
                        changePasswordOutputBoundary);

        final ChangePasswordController changePasswordController =
                new ChangePasswordController(changePasswordInteractor);

        loggedInView.setChangePasswordController(changePasswordController);

        return this;
    }

    public AppBuilder addLogoutUseCase() {

        final LogoutOutputBoundary logoutOutputBoundary =
                new LogoutPresenter(
                        viewManagerModel,
                        loggedInViewModel,
                        loginViewModel,
                        loginView,
                        profileOverviewViewModel);

        final LogoutInputBoundary logoutInteractor =
                new LogoutInteractor(
                        userDataAccessObject,
                        logoutOutputBoundary);

        final LogoutController logoutController =
                new LogoutController(logoutInteractor);

        profileOverviewView.setLogoutController(logoutController);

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
        final CommunityWarningsView warnings = new CommunityWarningsView(movieId,
                userDataAccessObject.getCurrentUsername(), communityWarnings);
        warnings.setSubmitWarning(new SubmitWarningInteractor(communityWarnings, warnings));
        if (openSubmitForm) {
            warnings.openSubmitForm();
        }
        final JButton back = new JButton("Back to movie details");
        back.addActionListener(event -> viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME));
        final JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEADING));
        navigation.add(back);
        communityCard.removeAll();
        communityCard.add(navigation, BorderLayout.NORTH);
        communityCard.add(warnings, BorderLayout.CENTER);
        viewSwitcher.switchTo(COMMUNITY_VIEW);
        communityCard.revalidate();
        communityCard.repaint();
    }

    /**
     * Connects the movie provider to the existing search and selected-details screens.
     *
     * <ul>
     *   <li>Input: configured movie ports and views registered through this builder.</li>
     *   <li>Action: installs search/details and selects connected or pending saved actions.</li>
     *   <li>Output: movie results appear normally; pending saves show an information dialog.</li>
     * </ul>
     *
     * <p>SOLID: SRP delegates movie wiring to one composition component. Pattern: Builder.
     *
     * @return this builder for the existing application chain
     */
    public AppBuilder addSearchMovieUseCase() {

        final MovieApiFactory movies = movieApi == null
                ? MovieApiFactory.fromConfiguration()
                : movieApi;

        final MovieFeature feature = new MovieFeature(movies);

        if (savedMoviesConnected) {
            feature.install(
                    cardPanel,
                    searchMovieView,
                    searchMovieViewModel,
                    profileOverviewView,
                    viewSwitcher,
                    savedMovies(),
                    profileOverviewViewModel);
        } else {
            feature.installPendingSavedMovies(
                    cardPanel,
                    searchMovieView,
                    searchMovieViewModel,
                    profileOverviewView,
                    viewSwitcher,
                    savedMoviesUnavailableAction);
        }
        final MovieMetadataPanel movieDetails =
                new MovieFeature(movies).install(cardPanel, searchMovieView, searchMovieViewModel,
                        profileOverviewView, viewSwitcher, savedMovies(), profileOverviewViewModel);
        cardPanel.add(communityCard, COMMUNITY_VIEW);
        movieDetails.setCommunityActions(
                id -> showCommunityWarnings(id, true), id -> showCommunityWarnings(id, false));

        if (searchSessionObserver == null) {

            supabaseSignupDataAccessObject();

            searchSessionObserver =
                    new interface_adapter.ViewManagerModelListener() {

                        private String lastUsername =
                                supabaseAuthDataAccessObject.getCurrentUsername();

                        @Override
                        public void viewChanged() {
                            final String username =
                                    supabaseAuthDataAccessObject.getCurrentUsername();

                            if (!java.util.Objects.equals(lastUsername, username)) {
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
                        supabaseChangePasswordDataAccessObject()
                );

        final LoggedInUserProfileDataAccessObject profileData =
                new LoggedInUserProfileDataAccessObject(
                        supabaseAuthDataAccessObject,
                        triggerProfileDataAccess,
                        InMemoryProfileDataAccessObject.withSampleUser());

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

        // Refresh the profile when the user returns to it.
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

            savedMovies = new FileSavedMoviesDataAccessObject(
                    java.nio.file.Path.of("saved_movies.csv"),
                    supabaseAuthDataAccessObject);
        }

        return savedMovies;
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
        analyzeView.setBackAction(() -> viewSwitcher.switchTo(SearchMovieViewModel.VIEW_NAME));
        cardPanel.add(analyzeView, AnalyzeViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addAnalyzeUseCase() {
        final AnalyzeInteractor interactor = new AnalyzeInteractor(
                new SrtCaptionSource(),
                new KeywordTriggerDetector(DefaultLexicon.forCategories(
                        userDataAccessObject.getAvailableTriggerCategories())),
                new AnalyzePresenter(analyzeViewModel),
                new CurrentUserSelectedTriggersDataAccessObject(userDataAccessObject));
        analyzeView.setAnalyzeController(new AnalyzeController(interactor));
        return this;
    }


    public JFrame build() {
        final JFrame application = new JFrame("User Login Example");
        application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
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
                new SupabaseTriggerProfileDataAccessObject(
                        supabaseHttpClient,
                        supabaseAuthDataAccessObject,
                        supabaseChangePasswordDataAccessObject()
                );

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