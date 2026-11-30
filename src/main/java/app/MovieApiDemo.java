package app;

import data_access.account.FileUserDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.account.UserFactory;
import interface_adapter.movie_api.MovieJsonOutput;
import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.search_movie.SearchMovieController;
import interface_adapter.search_movie.SearchMovieViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import org.json.JSONObject;
import use_case.account.change_password.ChangePasswordInputData;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
import use_case.account.change_password.ChangePasswordOutputData;
import use_case.account.login.LoginInputData;
import use_case.account.login.LoginInteractor;
import use_case.account.login.LoginOutputBoundary;
import use_case.account.login.LoginOutputData;
import view.MovieApiAttribution;
import view.MovieMetadataPanel;
import view.SearchMovieView;

/** Standalone API/CSV demonstration: run this main method directly in IntelliJ IDEA. */
public final class MovieApiDemo {
  private MovieApiDemo() {}

  /**
   * Runs the reusable panels, native JSON inspector and isolated CSV demonstration. Use --backend
   * to print API output and verify disk persistence without opening Swing.
   */
  public static void main(String[] args) {
    final boolean live = !java.util.Arrays.asList(args).contains("--offline");
    final MovieApiFactory movies =
        live ? MovieApiFactory.fromConfiguration() : MovieApiFactory.sampleData();
    final String mode =
        live
            ? "LIVE API — Powered by DoesTheDogDie.com"
            : "OFFLINE samples — explicitly selected with --offline";
    if (java.util.Arrays.asList(args).contains("--backend")) {
      System.out.println(mode);
      final MovieJsonOutput output = movies.jsonOutput();
      final JSONObject search = output.search("Inception");
      System.out.println("OUTPUT 1 — search JSON:\n" + search.toString(2));
      System.out.println(
          "OUTPUT 1 — selected movie JSON:\n"
              + output
                  .details(search.getJSONArray("items").getJSONObject(0).get("id").toString())
                  .toString(2));
      System.out.println(runCsvDemo(demoDirectory()));
      return;
    }
    SwingUtilities.invokeLater(
        () -> {
          final JFrame window = new JFrame("Toby — Movie API and CSV demo");
          window.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
          final JPanel content = new JPanel(new BorderLayout());
          content.add(new JLabel(mode), BorderLayout.NORTH);
          content.add(createDemoPanel(movies, !live), BorderLayout.CENTER);
          window.setContentPane(content);
          window.setSize(new Dimension(1180, 780));
          window.setLocationRelativeTo(null);
          window.setVisible(true);
        });
  }

  /**
   * Builds a demo from injected provider ports; also usable for headless panel integration tests.
   */
  public static JPanel createDemoPanel(MovieApiFactory movies) {
    return createDemoPanel(movies, false);
  }

  /** Allows a sample-only demo to retain the existing review-score filter. */
  public static JPanel createDemoPanel(MovieApiFactory movies, boolean movieRatingsAvailable) {
    final JTabbedPane tabs = new JTabbedPane();
    final CardLayout cards = new CardLayout();
    final JPanel moviePages = new JPanel(cards);
    final SearchMovieViewModel searchModel = new SearchMovieViewModel();
    final SearchMovieView search = new SearchMovieView(searchModel);
    search.setAuxiliaryActionsEnabled(false);
    search.setMovieRatingsAvailable(movieRatingsAvailable);
    search.setDataSourceLabel("OUTPUT 2 — reusable search and metadata panels");
    final SearchMovieController searches =
        new SearchMovieController(
            movies::search, searchModel, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
    search.setSearchMovieController(searches);
    final MovieMetadataViewModel detailModel = new MovieMetadataViewModel();
    final MovieMetadataController details =
        new MovieMetadataController(
            movies::details, detailModel, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
    final MovieMetadataPanel metadata = new MovieMetadataPanel(detailModel, details);
    metadata.setBackAction(() -> cards.show(moviePages, "search"));
    search.setMovieSelectedAction(
        id -> {
          cards.show(moviePages, "details");
          metadata.showMovie(id);
        });
    moviePages.add(search, "search");
    moviePages.add(metadata, "details");
    tabs.addTab("OUTPUT 2 — panels", moviePages);
    tabs.addTab("OUTPUT 1 — native JSON", jsonInspector(movies.jsonOutput()));
    tabs.addTab("CSV persistence demo", csvInspector());
    final JPanel result = new JPanel(new BorderLayout());
    result.add(tabs, BorderLayout.CENTER);
    result.add(new MovieApiAttribution(), BorderLayout.SOUTH);
    searches.loadFilterOptions();
    return result;
  }

  /** Returns the isolated demo location, separate from the main application's users.csv. */
  public static Path demoDirectory() {
    final String override = System.getenv("TRIGGER_DEMO_DATA_DIR");
    return override == null || override.isBlank()
        ? Path.of(System.getProperty("user.home"), ".trigger-warning", "demo")
        : Path.of(override).toAbsolutePath();
  }

  /**
   * Verifies real disk reload, login, password editing, selection editing and user isolation. Only
   * generated demo accounts are written; tests supply a temporary directory.
   */
  public static synchronized String runCsvDemo(Path directory) {
    final UserFactory factory = new UserFactory();
    final Path accounts = directory.resolve("users.csv").toAbsolutePath();
    final String username = "demo-" + UUID.randomUUID();
    FileUserDataAccessObject store = new FileUserDataAccessObject(accounts.toString(), factory);
    store.save(factory.create(username, "demo-initial"));
    final TriggerCategory category = new TriggerCategory("ddd:153", "Animal death");
    final TriggerPreference preference =
        new TriggerPreference(category, SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING);
    preference.selected();
    store.addPreference(username, preference);
    store = new FileUserDataAccessObject(accounts.toString(), factory);
    require(login(store, username, "demo-initial"), "Initial login after reload failed");
    require(store.getPreferences(username).size() == 1, "Preferences were not reloaded");
    new ChangePasswordInteractor(
            store,
            new ChangePasswordOutputBoundary() {
              @Override
              public void prepareSuccessView(ChangePasswordOutputData output) {
                // The subsequent disk reload verifies success independently of this callback.
              }

              @Override
              public void prepareFailView(String message) {
                throw new IllegalStateException(message);
              }
            },
            factory)
        .execute(new ChangePasswordInputData("demo-updated", username));
    store = new FileUserDataAccessObject(accounts.toString(), factory);
    require(!login(store, username, "demo-initial"), "Old password still accepted");
    require(login(store, username, "demo-updated"), "Updated password not saved");
    require(store.getPreferences(username).size() == 1, "Password change lost preferences");
    store.removePreference(username, category);
    require(
        new FileUserDataAccessObject(accounts.toString(), factory)
            .getPreferences(username)
            .isEmpty(),
        "Preference removal not saved");
    final TriggerPreference edited =
        new TriggerPreference(category, SeverityThreshold.HIGH, WarningResponse.MUTE_CONTENT);
    edited.selected();
    store.addPreference(username, edited);
    final String other = username + "-other";
    store.save(factory.create(other, "demo-other"));
    store = new FileUserDataAccessObject(accounts.toString(), factory);
    require(store.getPreferences(other).isEmpty(), "Preferences leaked between users");
    require(
        store.getPreferences(username).get(0).getSeverityThreshold() == SeverityThreshold.HIGH,
        "Edited preference not saved");
    return "PASS — saved accounts; reloaded and authenticated; changed password; rejected old "
        + "password; retained, removed, added and edited preferences; checked user isolation.\n"
        + "Demo user: "
        + username
        + "\nAccounts: "
        + store.getAccountPath()
        + "\nPreferences: "
        + store.getPreferencePath()
        + "\nLocal CSV storage belongs to this device/OS account; it is not cloud synchronization.";
  }

  private static JPanel jsonInspector(MovieJsonOutput movies) {
    final JPanel result = new JPanel(new BorderLayout());
    final JTextArea output = outputArea();
    final JTextField query = new JTextField("Inception", 24);
    final JTextField id = new JTextField(12);
    final JButton search = new JButton("Search JSON");
    final JButton details = new JButton("Details JSON");
    final JPanel controls = new JPanel();
    controls.add(new JLabel("Title:"));
    controls.add(query);
    controls.add(search);
    controls.add(new JLabel("Provider id:"));
    controls.add(id);
    controls.add(details);
    search.addActionListener(
        event -> {
          final String submittedQuery = query.getText();
          background(
              output,
              () -> {
                final JSONObject response = movies.search(submittedQuery);
                SwingUtilities.invokeLater(
                    () ->
                        id.setText(
                            response.getJSONArray("items").getJSONObject(0).get("id").toString()));
                return response.toString(2);
              });
        });
    details.addActionListener(
        event -> {
          final String selectedId = id.getText();
          background(output, () -> movies.details(selectedId).toString(2));
        });
    result.add(controls, BorderLayout.NORTH);
    result.add(new JScrollPane(output), BorderLayout.CENTER);
    return result;
  }

  private static JPanel csvInspector() {
    final JPanel result = new JPanel(new BorderLayout());
    final JTextArea output = outputArea();
    output.setText(
        "Writes generated demo accounts to:\n"
            + demoDirectory()
            + "\nClick to verify save/reload/login/password/preferences against real CSV files.");
    final JButton run = new JButton("Run CSV persistence demo");
    run.addActionListener(event -> background(output, () -> runCsvDemo(demoDirectory())));
    result.add(run, BorderLayout.NORTH);
    result.add(new JScrollPane(output), BorderLayout.CENTER);
    return result;
  }

  private static JTextArea outputArea() {
    final JTextArea result = new JTextArea();
    result.setEditable(false);
    return result;
  }

  private static void background(JTextArea output, java.util.function.Supplier<String> action) {
    output.setText("Running…");
    ForkJoinPool.commonPool()
        .execute(
            () -> {
              String response;
              try {
                response = action.get();
              } catch (RuntimeException exception) {
                response = exception.getClass().getSimpleName() + ": " + exception.getMessage();
              }
              final String value = response;
              SwingUtilities.invokeLater(
                  () -> {
                    output.setText(value);
                    output.setCaretPosition(0);
                  });
            });
  }

  private static boolean login(FileUserDataAccessObject store, String username, String password) {
    final AtomicBoolean success = new AtomicBoolean();
    new LoginInteractor(
            store,
            new LoginOutputBoundary() {
              @Override
              public void prepareSuccessView(LoginOutputData output) {
                success.set(true);
              }

              @Override
              public void prepareFailView(String message) {
                success.set(false);
              }
            })
        .execute(new LoginInputData(username, password));
    return success.get();
  }

  private static void require(boolean condition, String message) {
    if (!condition) {
      throw new IllegalStateException(message);
    }
  }
}
