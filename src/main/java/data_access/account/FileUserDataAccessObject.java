package data_access.account;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import entity.account.User;
import entity.account.UserFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import use_case.account.TriggerPreferencesDataAccessInterface;
import use_case.account.change_password.ChangePasswordUserDataAccessInterface;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.account.logout.LogoutUserDataAccessInterface;
import use_case.account.signup.SignupUserDataAccessInterface;

/**
 * Local account and trigger preference storage behind the existing account use-case ports.
 *
 * <p>Each mutation replaces one UTF-8 CSV table atomically before publishing its memory snapshot.
 * Account creation times and statistics survive password changes. Preferences are changed through
 * the preference port rather than by mutating an entity returned by {@link #get(String)}. Instances
 * are synchronized within one JVM; the application should share one instance per storage location.
 */
public class FileUserDataAccessObject
    implements SignupUserDataAccessInterface,
        LoginUserDataAccessInterface,
        ChangePasswordUserDataAccessInterface,
        LogoutUserDataAccessInterface,
        TriggerPreferencesDataAccessInterface {
  private static final List<String> LEGACY_HEADER = List.of("username", "password");
  private static final List<String> ACCOUNT_HEADER =
      List.of("username", "password", "account_created", "num_likes", "num_movie_ratings");
  private static final List<String> PREFERENCE_HEADER =
      List.of(
          "username",
          "trigger_id",
          "trigger_name",
          "severity_threshold",
          "warning_response",
          "selected");

  private final Path accountPath;
  private final Path preferencePath;
  private final Map<String, User> accounts = new HashMap<>();
  private String currentUsername;

  /**
   * Opens account storage and the sibling trigger_preferences.csv table.
   *
   * @param csvPath account CSV path, relative to the application's working directory if relative
   * @param userFactory factory for legacy account records
   */
  public FileUserDataAccessObject(String csvPath, UserFactory userFactory) {
    this(
        csvPath,
        Path.of(csvPath).toAbsolutePath().resolveSibling("trigger_preferences.csv").toString(),
        userFactory);
  }

  /**
   * Opens explicitly located account and preference tables.
   *
   * @param csvPath account table path
   * @param preferencesCsvPath trigger preference table path
   * @param userFactory factory for legacy account records
   */
  public FileUserDataAccessObject(
      String csvPath, String preferencesCsvPath, UserFactory userFactory) {
    Objects.requireNonNull(userFactory, "A user factory is required.");
    accountPath = Path.of(csvPath).toAbsolutePath().normalize();
    preferencePath = Path.of(preferencesCsvPath).toAbsolutePath().normalize();
    if (accountPath.equals(preferencePath)) {
      throw new IllegalArgumentException(
          "Account and preference tables must have different paths.");
    }
    try {
      loadAccounts(userFactory);
      loadPreferences();
      if (!Files.exists(accountPath) || Files.size(accountPath) == 0) {
        writeAccounts(accounts);
      }
    } catch (IOException | RuntimeException error) {
      throw new IllegalStateException("Cannot open local account storage.", error);
    }
  }

  /**
   * Saves account credentials and profile statistics. Existing preferences remain unchanged.
   *
   * @param user account snapshot; use the preference port to change its trigger preferences
   */
  @Override
  public synchronized void save(User user) {
    Objects.requireNonNull(user, "An account is required.");
    final Map<String, User> replacement = new HashMap<>(accounts);
    final User existing = accounts.get(user.getName());
    final User saved = copyUser(user);
    saved
        .getAccountInfo()
        .getPreferences()
        .keySet()
        .forEach(saved.getAccountInfo()::removePreference);
    if (existing != null) {
      existing
          .getAccountInfo()
          .getPreferences()
          .values()
          .forEach(preference -> putPreference(saved, preference));
    } else if (!user.getAccountInfo().getPreferences().isEmpty()) {
      throw new IllegalArgumentException(
          "Save the account before saving preferences through the preference port.");
    }
    replacement.put(saved.getName(), saved);
    commitAccounts(replacement);
  }

  /**
   * Returns an independent account snapshot, including persisted preference selections.
   *
   * @param username account name
   * @return account snapshot or null when missing
   */
  @Override
  public synchronized User get(String username) {
    final User user = accounts.get(username);
    return user == null ? null : copyUser(user);
  }

  @Override
  public synchronized void setCurrentUsername(String name) {
    if (name != null && !accounts.containsKey(name)) {
      throw new IllegalArgumentException("The account does not exist.");
    }
    currentUsername = name;
  }

  @Override
  public synchronized String getCurrentUsername() {
    return currentUsername;
  }

  @Override
  public synchronized boolean existsByName(String identifier) {
    return accounts.containsKey(identifier);
  }

  /**
   * Changes credentials while retaining the stored creation time, statistics, and preferences.
   *
   * @param user existing username and replacement password
   */
  @Override
  public synchronized void changePassword(User user) {
    Objects.requireNonNull(user, "An account is required.");
    final User existing = requireUser(user.getName());
    final User replacement =
        new User(user.getName(), user.getPassword(), copyProfile(existing.getAccountInfo()));
    final Map<String, User> updated = new HashMap<>(accounts);
    updated.put(user.getName(), replacement);
    commitAccounts(updated);
  }

  @Override
  public synchronized List<TriggerPreference> getPreferences(String username) {
    final List<TriggerPreference> result = new ArrayList<>();
    requireUser(username)
        .getAccountInfo()
        .getPreferences()
        .values()
        .forEach(preference -> result.add(copyPreference(preference)));
    result.sort(Comparator.comparing(preference -> preference.getCategory().getName()));
    return List.copyOf(result);
  }

  @Override
  public synchronized void savePreferences(String username, List<TriggerPreference> preferences) {
    requireUser(username);
    if (preferences == null) {
      throw new IllegalArgumentException("Preferences cannot be null.");
    }
    final List<TriggerPreference> copies = new ArrayList<>();
    final Set<TriggerCategory> categories = new HashSet<>();
    for (TriggerPreference preference : preferences) {
      validatePreference(preference);
      if (!categories.add(preference.getCategory())) {
        throw new IllegalArgumentException("Trigger categories cannot be duplicated.");
      }
      copies.add(copyPreference(preference));
    }
    final Map<String, User> updated = new HashMap<>(accounts);
    final User replacement = copyUser(accounts.get(username));
    replacement
        .getAccountInfo()
        .getPreferences()
        .keySet()
        .forEach(replacement.getAccountInfo()::removePreference);
    copies.forEach(preference -> putPreference(replacement, preference));
    updated.put(username, replacement);
    try {
      writePreferences(updated);
    } catch (IOException error) {
      throw new IllegalStateException("Cannot save trigger preferences.", error);
    }
    accounts.clear();
    accounts.putAll(updated);
  }

  @Override
  public synchronized void addPreference(String username, TriggerPreference preference) {
    validatePreference(preference);
    final List<TriggerPreference> replacement = new ArrayList<>(getPreferences(username));
    replacement.removeIf(existing -> existing.getCategory().equals(preference.getCategory()));
    replacement.add(preference);
    savePreferences(username, replacement);
  }

  @Override
  public synchronized void removePreference(String username, TriggerCategory category) {
    if (category == null) {
      throw new IllegalArgumentException("A trigger category is required.");
    }
    final List<TriggerPreference> replacement = new ArrayList<>(getPreferences(username));
    replacement.removeIf(preference -> preference.getCategory().equals(category));
    savePreferences(username, replacement);
  }

  /**
   * Returns the actual account file location for demos and diagnostics.
   *
   * @return absolute account CSV path
   */
  public Path getAccountPath() {
    return accountPath;
  }

  /**
   * Returns the actual preference file location for demos and diagnostics.
   *
   * @return absolute trigger preference CSV path
   */
  public Path getPreferencePath() {
    return preferencePath;
  }

  private void loadAccounts(UserFactory factory) throws IOException {
    if (!Files.exists(accountPath)
        || Files.isRegularFile(accountPath) && Files.size(accountPath) == 0) {
      return;
    }
    final List<List<String>> records =
        CsvFile.readEither(accountPath, ACCOUNT_HEADER, LEGACY_HEADER);
    for (List<String> row : records) {
      final User user;
      if (row.size() == LEGACY_HEADER.size()) {
        user = factory.create(row.get(0), row.get(1));
      } else {
        final TriggerProfile profile =
            new TriggerProfile(
                LocalDateTime.parse(row.get(2)),
                Integer.parseInt(row.get(3)),
                Integer.parseInt(row.get(4)));
        user = new User(row.get(0), row.get(1), profile);
      }
      if (accounts.putIfAbsent(user.getName(), user) != null) {
        throw new IOException("Duplicate account in CSV storage.");
      }
    }
  }

  private void loadPreferences() throws IOException {
    for (List<String> row : CsvFile.read(preferencePath, PREFERENCE_HEADER)) {
      final User user = accounts.get(row.get(0));
      if (user == null || !(row.get(5).equals("true") || row.get(5).equals("false"))) {
        throw new IOException("Invalid user or selection in preference CSV storage.");
      }
      final TriggerPreference preference =
          new TriggerPreference(
              new TriggerCategory(row.get(1), row.get(2)),
              SeverityThreshold.valueOf(row.get(3)),
              WarningResponse.valueOf(row.get(4)));
      validatePreference(preference);
      if (user.getAccountInfo().hasPreference(preference.getCategory())) {
        throw new IOException("Duplicate trigger category in preference CSV storage.");
      }
      if (Boolean.parseBoolean(row.get(5))) {
        preference.selected();
      }
      putPreference(user, preference);
    }
  }

  private User requireUser(String username) {
    final User user = accounts.get(username);
    if (user == null) {
      throw new IllegalArgumentException("The account does not exist.");
    }
    return user;
  }

  private void commitAccounts(Map<String, User> replacement) {
    try {
      writeAccounts(replacement);
    } catch (IOException error) {
      throw new IllegalStateException("Cannot save account information.", error);
    }
    accounts.clear();
    accounts.putAll(replacement);
  }

  private void writeAccounts(Map<String, User> values) throws IOException {
    final List<List<String>> records = new ArrayList<>();
    final List<String> names = new ArrayList<>(values.keySet());
    names.sort(String::compareTo);
    for (String name : names) {
      final User user = values.get(name);
      final TriggerProfile profile = user.getAccountInfo();
      records.add(
          List.of(
              name,
              user.getPassword(),
              profile.getAccountCreated().toString(),
              Integer.toString(profile.getNumLikes()),
              Integer.toString(profile.getNumMovieRatings())));
    }
    CsvFile.write(accountPath, ACCOUNT_HEADER, records);
  }

  private void writePreferences(Map<String, User> values) throws IOException {
    final List<List<String>> records = new ArrayList<>();
    final List<String> names = new ArrayList<>(values.keySet());
    names.sort(String::compareTo);
    for (String name : names) {
      final List<TriggerPreference> preferences =
          new ArrayList<>(values.get(name).getAccountInfo().getPreferences().values());
      preferences.sort(Comparator.comparing(preference -> preference.getCategory().getName()));
      for (TriggerPreference preference : preferences) {
        records.add(
            List.of(
                name,
                preference.getCategory().getName(),
                preference.getCategory().getDisplayName(),
                preference.getSeverityThreshold().name(),
                preference.getWarningResponse().name(),
                Boolean.toString(preference.isSelected())));
      }
    }
    CsvFile.write(preferencePath, PREFERENCE_HEADER, records);
  }

  private static void validatePreference(TriggerPreference preference) {
    if (preference == null
        || preference.getCategory().getName() == null
        || preference.getCategory().getName().isBlank()
        || preference.getCategory().getDisplayName() == null
        || preference.getCategory().getDisplayName().isBlank()) {
      throw new IllegalArgumentException("Trigger identifiers and names cannot be blank.");
    }
  }

  private static User copyUser(User user) {
    return new User(user.getName(), user.getPassword(), copyProfile(user.getAccountInfo()));
  }

  private static TriggerProfile copyProfile(TriggerProfile original) {
    final TriggerProfile copy =
        new TriggerProfile(
            original.getAccountCreated(), original.getNumLikes(), original.getNumMovieRatings());
    original
        .getPreferences()
        .values()
        .forEach(
            preference -> {
              final TriggerPreference snapshot = copyPreference(preference);
              copy.addPreference(snapshot.getCategory(), snapshot);
            });
    return copy;
  }

  private static void putPreference(User user, TriggerPreference preference) {
    final TriggerPreference copy = copyPreference(preference);
    user.getAccountInfo().addPreference(copy.getCategory(), copy);
  }

  private static TriggerPreference copyPreference(TriggerPreference original) {
    final TriggerCategory category = original.getCategory();
    final TriggerPreference copy =
        new TriggerPreference(
            new TriggerCategory(category.getName(), category.getDisplayName()),
            original.getSeverityThreshold(),
            original.getWarningResponse());
    if (original.isSelected()) {
      copy.selected();
    }
    return copy;
  }
}
