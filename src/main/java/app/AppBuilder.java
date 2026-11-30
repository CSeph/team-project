package app;

import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.profile.InMemoryProfileDataAccessObject;
import data_access.profile.LoggedInUserProfileDataAccessObject;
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
import interface_adapter.account.signup.SignupController;
import interface_adapter.account.signup.SignupPresenter;
import interface_adapter.account.signup.SignupViewModel;
import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.navigation.ViewManagerSwitcher;
import interface_adapter.navigation.ViewSwitcher;
import interface_adapter.profile_overview.ProfileOverviewController;
import interface_adapter.profile_overview.ProfileOverviewPresenter;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import interface_adapter.saved_movies.SavedMoviesController;
import interface_adapter.saved_movies.SavedMoviesViewModel;
import interface_adapter.search_movie.SearchMovieController;
import interface_adapter.search_movie.SearchMovieViewModel;
import java.awt.CardLayout;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import use_case.account.change_password.ChangePasswordInputBoundary;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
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
import use_case.saved_movies.SavedMoviesInteractor;
import view.LoggedInView;
import view.LoginView;
import view.MovieMetadataPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;
import view.SignupView;
import view.ViewManager;

/** Composes existing account, profile, search, and movie-metadata application components. */
public class AppBuilder {
  private final JPanel cardPanel = new JPanel();
  private final CardLayout cardLayout = new CardLayout();
  final UserFactory userFactory = new UserFactory();
  final ViewManagerModel viewManagerModel = new ViewManagerModel();
  ViewManager viewManager = new ViewManager(cardPanel, cardLayout, viewManagerModel);

  // set which data access implementation to use, can be any
  // of the classes from the data_access package

  // DAO version using local file storage
  final FileUserDataAccessObject userDataAccessObject;
  private final SavedMoviesDataAccessInterface savedMoviesDataAccessObject;

  private SignupView signupView;
  private SignupViewModel signupViewModel;
  private LoginViewModel loginViewModel;
  private LoggedInViewModel loggedInViewModel;
  private LoggedInView loggedInView;
  private LoginView loginView;
  private SearchMovieViewModel searchMovieViewModel;
  private SearchMovieView searchMovieView;
  private ProfileOverviewViewModel profileOverviewViewModel;
  private ProfileOverviewView profileOverviewView;
  private final ViewSwitcher viewSwitcher = new ViewManagerSwitcher(viewManagerModel);
  private final MovieApiFactory movieApi;
  private final Executor movieWorker = ForkJoinPool.commonPool();

  /** Creates the application composition and initializes its card container. */
  public AppBuilder() {
    this(new FileUserDataAccessObject("users.csv", new UserFactory()));
  }

  AppBuilder(FileUserDataAccessObject accounts) {
    this(MovieApiFactory.fromConfiguration(), accounts);
  }

  AppBuilder(MovieApiFactory movies, FileUserDataAccessObject accounts) {
    movieApi = Objects.requireNonNull(movies);
    userDataAccessObject = Objects.requireNonNull(accounts);
    savedMoviesDataAccessObject =
        new FileSavedMoviesDataAccessObject(
            accounts.getAccountPath().resolveSibling("saved_movies.csv"), accounts);
    cardPanel.setLayout(cardLayout);
  }

  /**
   * Creates and registers the existing signup screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addSignupView() {
    signupViewModel = new SignupViewModel();
    signupView = new SignupView(signupViewModel);
    cardPanel.add(signupView, SignupViewModel.VIEW_NAME);
    return this;
  }

  /**
   * Creates and registers the existing login screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addLoginView() {
    loginViewModel = new LoginViewModel();
    loginView = new LoginView(loginViewModel);
    cardPanel.add(loginView, LoginViewModel.VIEW_NAME);
    return this;
  }

  /**
   * Creates and registers the existing logged-in account screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addLoggedInView() {
    loggedInViewModel = new LoggedInViewModel();
    loggedInView = new LoggedInView(loggedInViewModel);
    cardPanel.add(loggedInView, LoggedInViewModel.VIEW_NAME);
    return this;
  }

  /**
   * Connects signup input and output boundaries to the existing account screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addSignupUseCase() {
    final SignupOutputBoundary signupOutputBoundary =
        new SignupPresenter(viewManagerModel, signupViewModel, loginViewModel);
    final SignupInputBoundary userSignupInteractor =
        new SignupInteractor(userDataAccessObject, signupOutputBoundary, userFactory);

    SignupController controller = new SignupController(userSignupInteractor);
    signupView.setSignupController(controller);
    return this;
  }

  /**
   * Connects login input and output boundaries to the existing account screens.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addLoginUseCase() {
    final LoginOutputBoundary loginOutputBoundary =
        new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel);
    final LoginInputBoundary loginInteractor =
        new LoginInteractor(userDataAccessObject, loginOutputBoundary);

    LoginController loginController = new LoginController(loginInteractor);
    loginView.setLoginController(loginController);
    return this;
  }

  /**
   * Connects password editing to the existing account persistence adapter.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addChangePasswordUseCase() {
    final ChangePasswordOutputBoundary changePasswordOutputBoundary =
        new ChangePasswordPresenter(loggedInViewModel);

    final ChangePasswordInputBoundary changePasswordInteractor =
        new ChangePasswordInteractor(
            userDataAccessObject, changePasswordOutputBoundary, userFactory);

    ChangePasswordController changePasswordController =
        new ChangePasswordController(changePasswordInteractor);
    loggedInView.setChangePasswordController(changePasswordController);
    return this;
  }

  /**
   * Adds the Logout Use Case to the application.
   *
   * @return this builder
   */
  public AppBuilder addLogoutUseCase() {
    final LogoutOutputBoundary logoutOutputBoundary =
        new LogoutPresenter(viewManagerModel, loggedInViewModel, loginViewModel);

    final LogoutInputBoundary logoutInteractor =
        new LogoutInteractor(userDataAccessObject, logoutOutputBoundary);

    final LogoutController logoutController = new LogoutController(logoutInteractor);
    loggedInView.setLogoutController(logoutController);
    return this;
  }

  /**
   * Creates and registers the existing movie-search screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addSearchMovieView() {
    searchMovieViewModel = new SearchMovieViewModel();
    searchMovieView = new SearchMovieView(searchMovieViewModel);
    searchMovieView.setMovieSelectedAction(movieId -> showComingSoon("Movie Details (Toby)"));
    searchMovieView.setUploadAction(() -> showComingSoon("Upload Your Own Media (Emirhan)"));
    cardPanel.add(searchMovieView, SearchMovieViewModel.VIEW_NAME);
    return this;
  }

  /**
   * Creates and registers the existing account profile screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addProfileOverviewView() {
    profileOverviewViewModel = new ProfileOverviewViewModel();
    profileOverviewView = new ProfileOverviewView(profileOverviewViewModel);
    profileOverviewView.setMovieSelectedAction(movieId -> showComingSoon("Movie Details (Toby)"));
    profileOverviewView.setManagePreferencesAction(
        () -> showComingSoon("Edit Profile Settings (Sarina)"));
    profileOverviewView.setSignOutAction(
        () -> showComingSoon("Sign Out (LogoutPresenter is not finished yet)"));
    cardPanel.add(profileOverviewView, ProfileOverviewViewModel.VIEW_NAME);
    return this;
  }

  /**
   * Connects asynchronous movie searching to the existing search screen.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addSearchMovieUseCase() {
    final SearchMovieController controller =
        new SearchMovieController(
            movieApi::search, searchMovieViewModel, movieWorker, SwingUtilities::invokeLater);
    searchMovieView.setSearchMovieController(controller);
    searchMovieView.setMovieRatingsAvailable(false);
    searchMovieView.setDataSourceLabel("Movie source: DoesTheDogDie API");
    controller.loadFilterOptions();
    return this;
  }

  /** Connects existing search/profile selections to OUTPUT 2 without changing those workflows. */
  public AppBuilder addMovieMetadataUseCase() {
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataController controller =
        new MovieMetadataController(
            movieApi::details, model, movieWorker, SwingUtilities::invokeLater);
    final MovieMetadataPanel panel = new MovieMetadataPanel(model, controller);
    final SavedMoviesViewModel savedMoviesModel = new SavedMoviesViewModel();
    final SavedMoviesController savedMoviesController =
        new SavedMoviesController(
            output -> new SavedMoviesInteractor(savedMoviesDataAccessObject, output),
            savedMoviesModel,
            profileOverviewViewModel,
            userDataAccessObject::getCurrentUsername,
            movieWorker,
            SwingUtilities::invokeLater);
    panel.setSavedMoviesController(savedMoviesController, savedMoviesModel);
    panel.setBackAction(() -> viewSwitcher.switchTo(SearchMovieViewModel.VIEW_NAME));
    cardPanel.add(panel, MovieMetadataViewModel.VIEW_NAME);
    final java.util.function.Consumer<String> selectMovie =
        id -> {
          viewSwitcher.switchTo(MovieMetadataViewModel.VIEW_NAME);
          panel.showMovie(id);
        };
    searchMovieView.setMovieSelectedAction(selectMovie);
    if (profileOverviewView != null) {
      profileOverviewView.setMovieSelectedAction(selectMovie);
      profileOverviewView.setMovieRemovedAction(savedMoviesController::remove);
    }
    return this;
  }

  /**
   * Connects account-profile loading to the existing profile and search screens.
   *
   * @return this builder for method chaining
   */
  public AppBuilder addProfileOverviewUseCase() {
    final ProfileOverviewPresenter presenter =
        new ProfileOverviewPresenter(profileOverviewViewModel, viewSwitcher);
    final OverviewInteractor interactor =
        new OverviewInteractor(
            new LoggedInUserProfileDataAccessObject(
                userDataAccessObject,
                InMemoryProfileDataAccessObject.withSampleUser(),
                savedMoviesDataAccessObject),
            presenter);
    final ProfileOverviewController controller = new ProfileOverviewController(interactor);
    profileOverviewView.setProfileOverviewController(controller);
    searchMovieView.setProfileOverviewController(controller);
    return this;
  }

  private void showComingSoon(String screenName) {
    JOptionPane.showMessageDialog(
        cardPanel,
        "The " + screenName + " screen is not connected yet.",
        "Coming soon",
        JOptionPane.INFORMATION_MESSAGE);
  }

  /**
   * Builds the application frame and selects the initial signup screen.
   *
   * @return a frame containing the registered views
   */
  public JFrame build() {
    final JFrame application = new JFrame("User Login Example");
    application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

    application.add(buildContent());
    return application;
  }

  /**
   * Returns the same application cards used by build, without constructing a native frame.
   *
   * @return the composed content, initially displaying the existing signup screen
   */
  public JPanel buildContent() {
    viewManagerModel.setState(SignupViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
    return cardPanel;
  }
}
