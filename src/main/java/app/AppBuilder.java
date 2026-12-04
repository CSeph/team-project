package app;

import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.trigger_warning.FileCommunityWarningDataAccessObject;
import interface_adapter.movie_details.MovieMetadataViewModel;
import entity.TriggerCategory;
import use_case.submit_warning.SubmitWarningInteractor;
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
import use_case.account.change_password.ChangePasswordInputBoundary;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileInteractor;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputBoundary;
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

import data_access.movie.InMemoryMovieDataAccessObject;
import data_access.movie.SampleMovies;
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
import interface_adapter.search_movie.SearchMovieController;
import interface_adapter.search_movie.SearchMoviePresenter;
import interface_adapter.search_movie.SearchMovieViewModel;
import use_case.mainpage_overview.OverviewInteractor;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.search_movie.SearchMovieInteractor;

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
    ViewManager viewManager = new ViewManager(cardPanel, cardLayout, viewManagerModel);

    // DAO using local file storage
    final FileUserDataAccessObject userDataAccessObject = new FileUserDataAccessObject("users.csv", userFactory);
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
    private final ViewSwitcher viewSwitcher = new ViewManagerSwitcher(viewManagerModel);
    private EditTriggerProfileViewModel editTriggerProfileViewModel;
    private EditTriggerProfileView editTriggerProfileView;

    private AnalyzeViewModel analyzeViewModel;
    private AnalyzeView analyzeView;

    private EditTriggerProfileController editTriggerProfileController;
    private MovieApiFactory movieApi;
    private SavedMoviesDataAccessInterface savedMovies;
    private boolean savedMoviesConnected;
    private java.util.function.Consumer<String> savedMoviesUnavailableAction = action ->
            JOptionPane.showMessageDialog(cardPanel, action + " has not been connected yet.",
                    "Coming soon", JOptionPane.INFORMATION_MESSAGE);
    private interface_adapter.ViewManagerModelListener searchSessionObserver;

    public AppBuilder() {
        cardPanel.setLayout(cardLayout);
    }

    /**
     * Supplies an interchangeable movie provider while retaining the existing account composition.
     * <ul>
     *   <li>Input: movie-provider ports supplied by a search integration test.</li>
     *   <li>Action: initializes the existing application and selects the movie dependency.</li>
     *   <li>Output: the provider is consumed by {@link #addSearchMovieUseCase()}.</li>
     * </ul>
     *
     * <p>SOLID: DIP keeps movie transport interchangeable through application boundaries.
     * Pattern: Builder composes the unchanged account flows with the movie feature.
     *
     * @param movies movie-provider factory
     */
    AppBuilder(MovieApiFactory movies) {
        this();
        movieApi = java.util.Objects.requireNonNull(movies);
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
        final SignupOutputBoundary signupOutputBoundary = new SignupPresenter(viewManagerModel, signupViewModel, loginViewModel);
        final SignupInputBoundary userSignupInteractor = new SignupInteractor(userDataAccessObject, signupOutputBoundary, userFactory);

        SignupController controller = new SignupController(userSignupInteractor);
        signupView.setSignupController(controller);
        return this;
    }

    public AppBuilder addLoginUseCase() {
        final LoginOutputBoundary loginOutputBoundary = new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel);
        final LoginInputBoundary loginInteractor = new LoginInteractor(userDataAccessObject, loginOutputBoundary);
        loginController = new LoginController(loginInteractor);
        loginView.setLoginController(loginController);
        signupView.setLoginController(loginController);
        return this;
    }

    public AppBuilder addChangePasswordUseCase() {
        final ChangePasswordOutputBoundary changePasswordOutputBoundary = new ChangePasswordPresenter(loggedInViewModel);
        final ChangePasswordInputBoundary changePasswordInteractor = new ChangePasswordInteractor(userDataAccessObject, changePasswordOutputBoundary, userFactory);

        ChangePasswordController changePasswordController = new ChangePasswordController(changePasswordInteractor);
        loggedInView.setChangePasswordController(changePasswordController);
        return this;
    }

    /**
     * Adds the Logout Use Case to the application.
     *
     * @return this builder
     */
    public AppBuilder addLogoutUseCase() {
        final LogoutOutputBoundary logoutOutputBoundary = new LogoutPresenter(viewManagerModel, loggedInViewModel, loginViewModel, loginView, profileOverviewViewModel);
        final LogoutInputBoundary logoutInteractor = new LogoutInteractor(userDataAccessObject, logoutOutputBoundary);

        LogoutController logoutController = new LogoutController(logoutInteractor);
        profileOverviewView.setLogoutController(logoutController);
        return this;
    }

    public AppBuilder addSearchMovieView() {
        searchMovieViewModel = new SearchMovieViewModel();
        searchMovieView = new SearchMovieView(searchMovieViewModel);
        searchMovieView.setMovieSelectedAction(movieId -> showComingSoon("Movie Details (Toby)"));
        searchMovieView.setUploadAction(() -> viewSwitcher.switchTo(AnalyzeViewModel.VIEW_NAME));
        cardPanel.add(searchMovieView, SearchMovieViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addProfileOverviewView() {
        profileOverviewViewModel = new ProfileOverviewViewModel();
        profileOverviewView = new ProfileOverviewView(profileOverviewViewModel);
        profileOverviewView.setMovieSelectedAction(movieId -> showComingSoon("Movie Details (Toby)"));
        profileOverviewView.setManagePreferencesAction(() -> editTriggerProfileController.loadPreferences());

        cardPanel.add(profileOverviewView, ProfileOverviewViewModel.VIEW_NAME);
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
                ? MovieApiFactory.fromConfiguration() : movieApi;
        final MovieFeature feature = new MovieFeature(movies);
        if (savedMoviesConnected) {
            feature.install(cardPanel, searchMovieView, searchMovieViewModel,
                    profileOverviewView, viewSwitcher, savedMovies(), profileOverviewViewModel);
        } else {
            feature.installPendingSavedMovies(cardPanel, searchMovieView, searchMovieViewModel,
                    profileOverviewView, viewSwitcher, savedMoviesUnavailableAction);
        }
        final MovieMetadataPanel movieDetails =
                new MovieFeature(movies).install(cardPanel, searchMovieView, searchMovieViewModel,
                        profileOverviewView, viewSwitcher, savedMovies(), profileOverviewViewModel);
        cardPanel.add(communityCard, COMMUNITY_VIEW);
        movieDetails.setCommunityActions(
                id -> showCommunityWarnings(id, true), id -> showCommunityWarnings(id, false));
        if (searchSessionObserver == null) {
            searchSessionObserver = new interface_adapter.ViewManagerModelListener() {
                private String lastUsername = userDataAccessObject.getCurrentUsername();

                /**
                 * Clears search only when navigation observes a different account session.
                 *
                 * <ul>
                 *   <li>Input: existing login, logout, signup, or settings navigation
                 *       notifies.</li>
                 *   <li>Action: compares account names and resets search before the next
                 *       action.</li>
                 *   <li>Output: another account cannot see or repopulate the previous search.</li>
                 * </ul>
                 *
                 * <p>SOLID: OCP extends cleanup without account changes. Pattern: Observer.
                 */
                @Override
                public void viewChanged() {
                    final String username = userDataAccessObject.getCurrentUsername();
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

    /**
     * Exposes the composed cards for a movie integration test without creating a native frame.
     * <ul>
     *   <li>Input: views registered through this builder's existing methods.</li>
     *   <li>Action: selects the same initial login card as {@link #build()}.</li>
     *   <li>Output: the card container is returned to the integration test.</li>
     * </ul>
     *
     * <p>SOLID: SRP leaves retrieval to the movie feature. Pattern: Builder exposes its result.
     *
     * @return the composed application cards
     */
    public JPanel buildContent() {
        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
        return cardPanel;
    }

    /**
     * Adds persistent saved cards to the existing profile composition.
     *
     * <ul>
     *   <li>Input: the existing account/profile providers and the shared saved-movie port.</li>
     *   <li>Action: decorates movie retrieval and refreshes the visible profile.</li>
     *   <li>Output: the presenter renders saved cards with the existing profile fields.</li>
     * </ul>
     *
     * <p>SOLID: OCP extends saved movies through a decorator. Patterns: Builder and Decorator.
     *
     * @return this builder for the unchanged application chain
     */
    public AppBuilder addProfileOverviewUseCase() {
        final ProfileOverviewPresenter presenter = new ProfileOverviewPresenter(profileOverviewViewModel, viewSwitcher);

        final OverviewInteractor interactor = new OverviewInteractor(
                new SavedMoviesProfileDataAccessObject(new LoggedInUserProfileDataAccessObject(
                        userDataAccessObject, userDataAccessObject,
                        InMemoryProfileDataAccessObject.withSampleUser()),
                        savedMovies()), presenter);

        final ProfileOverviewController controller = new ProfileOverviewController(interactor);
        profileOverviewView.setProfileOverviewController(controller);
        searchMovieView.setProfileOverviewController(controller);
        profileOverviewView.addComponentListener(new java.awt.event.ComponentAdapter() {
            /**
             * Refreshes saved cards after returning from account settings.
             *
             * <ul>
             *   <li>Input: Swing reports that the existing profile card is now visible.</li>
             *   <li>Action: invokes the existing overview controller.</li>
             *   <li>Output: saved cards and owner updates reach the profile model.</li>
             * </ul>
             *
             * <p>SOLID: DIP reuses the profile input boundary. Pattern: Observer.
             *
             * @param event Swing component-visibility notification
             */
            @Override
            public void componentShown(java.awt.event.ComponentEvent event) {
                if (profileOverviewView.isVisible()) {
                    controller.execute();
                }
            }
        });
        profileOverviewView.setProfileOverviewController(controller);
        searchMovieView.setProfileOverviewController(controller);
        return this;
    }

    /**
     * Shares one saved-movie store between the details and profile features.
     *
     * <ul>
     *   <li>Input: the existing account session and application's working directory.</li>
     *   <li>Action: opens the sibling movie CSV once without changing account persistence.</li>
     *   <li>Output: movie composition receives the shared application-owned persistence port.</li>
     * </ul>
     *
     * <p>SOLID: SRP isolates collection construction. Pattern: Builder composition helper.
     *
     * @return the shared saved-movie persistence boundary
     */
    private SavedMoviesDataAccessInterface savedMovies() {
        if (savedMovies == null) {
            savedMovies = new FileSavedMoviesDataAccessObject(
                    java.nio.file.Path.of("saved_movies.csv"), userDataAccessObject);
        }
        return savedMovies;
    }

    private void showComingSoon(String screenName) {
        JOptionPane.showMessageDialog(cardPanel, "The " + screenName + " screen is not connected yet.", "Coming soon", JOptionPane.INFORMATION_MESSAGE);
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
        editTriggerProfileView = new EditTriggerProfileView(editTriggerProfileViewModel);
        // Connect Explore to the same LoginController.
        editTriggerProfileView.setLoginController(loginController);
        cardPanel.add(editTriggerProfileView, EditTriggerProfileViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addEditTriggerProfileUseCase() {
        EditTriggerProfileOutputBoundary presenter = new EditTriggerProfilePresenter(editTriggerProfileViewModel, viewSwitcher);
        EditTriggerProfileInputBoundary interactor = new EditTriggerProfileInteractor(userDataAccessObject, presenter);
        editTriggerProfileController = new EditTriggerProfileController(interactor);
        editTriggerProfileView.setController(editTriggerProfileController);
        editTriggerProfileView.setCancelAction(() -> viewSwitcher.switchTo(ProfileOverviewViewModel.VIEW_NAME));
        return this;
    }
}
