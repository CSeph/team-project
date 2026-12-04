package app;

import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.supabase.SupabaseConfig;
import data_access.supabase.SupabaseHttpClient;
import data_access.supabase.SupabaseAuthDataAccessObject;
import data_access.supabase.SupabaseProfileDataAccessObject;
import data_access.supabase.SupabaseSignupUserDataAccessObject;
import data_access.supabase.SupabaseLoginUserDataAccessObject;
import data_access.supabase.SupabaseChangePasswordUserDataAccessObject;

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
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

public class AppBuilder {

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
    private SupabaseChangePasswordUserDataAccessObject supabaseChangePasswordDataAccessObject;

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

            final HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

            supabaseHttpClient = new SupabaseHttpClient(
                    client,
                    URI.create(SupabaseConfig.SUPABASE_URL),
                    SupabaseConfig.SUPABASE_KEY);

            supabaseAuthDataAccessObject =
                    new SupabaseAuthDataAccessObject(supabaseHttpClient);

            supabaseProfileDataAccessObject =
                    new SupabaseProfileDataAccessObject(supabaseHttpClient);

            supabaseSignupDataAccessObject =
                    new SupabaseSignupUserDataAccessObject(
                            supabaseAuthDataAccessObject,
                            supabaseProfileDataAccessObject);
        }

        return supabaseSignupDataAccessObject;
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

        // Initialize Supabase and reuse the authentication DAO already used by signup.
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
        // Initialize the shared Supabase session and HTTP client.
        supabaseSignupDataAccessObject();

        supabaseChangePasswordDataAccessObject =
                new SupabaseChangePasswordUserDataAccessObject(
                        supabaseAuthDataAccessObject,
                        supabaseHttpClient);

        final ChangePasswordOutputBoundary changePasswordOutputBoundary =
                new ChangePasswordPresenter(loggedInViewModel);

        final ChangePasswordInputBoundary changePasswordInteractor =
                new ChangePasswordInteractor(
                        supabaseChangePasswordDataAccessObject,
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
                () -> showComingSoon("Upload Your Own Media (Emirhan)"));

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
        }
        else {
            feature.installPendingSavedMovies(
                    cardPanel,
                    searchMovieView,
                    searchMovieViewModel,
                    profileOverviewView,
                    viewSwitcher,
                    savedMoviesUnavailableAction);
        }

        if (searchSessionObserver == null) {
            searchSessionObserver =
                    new interface_adapter.ViewManagerModelListener() {

                        private String lastUsername =
                                userDataAccessObject.getCurrentUsername();

                        @Override
                        public void viewChanged() {
                            final String username =
                                    userDataAccessObject.getCurrentUsername();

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

        final ProfileOverviewPresenter presenter =
                new ProfileOverviewPresenter(
                        profileOverviewViewModel,
                        viewSwitcher);

        final OverviewInteractor interactor =
                new OverviewInteractor(
                        new SavedMoviesProfileDataAccessObject(
                                new LoggedInUserProfileDataAccessObject(
                                        userDataAccessObject,
                                        userDataAccessObject,
                                        InMemoryProfileDataAccessObject.withSampleUser()),
                                savedMovies()),
                        presenter);

        final ProfileOverviewController controller =
                new ProfileOverviewController(interactor);

        profileOverviewView.setProfileOverviewController(controller);
        searchMovieView.setProfileOverviewController(controller);

        return this;
    }

    private SavedMoviesDataAccessInterface savedMovies() {
        if (savedMovies == null) {
            savedMovies = new FileSavedMoviesDataAccessObject(
                    java.nio.file.Path.of("saved_movies.csv"),
                    userDataAccessObject);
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
        final EditTriggerProfileOutputBoundary presenter =
                new EditTriggerProfilePresenter(
                        editTriggerProfileViewModel,
                        viewSwitcher);

        final EditTriggerProfileInputBoundary interactor =
                new EditTriggerProfileInteractor(
                        userDataAccessObject,
                        presenter);

        editTriggerProfileController =
                new EditTriggerProfileController(interactor);

        editTriggerProfileView.setController(editTriggerProfileController);

        editTriggerProfileView.setCancelAction(
                () -> viewSwitcher.switchTo(ProfileOverviewViewModel.VIEW_NAME));

        return this;
    }
}