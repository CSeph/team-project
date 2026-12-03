package data_access.account;

import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import use_case.account.TriggerPreferencesDataAccessInterface;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessException;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;

/**
 * Adapts the movie demo's preference port to the team's existing account-settings persistence.
 *
 * <ul>
 *   <li>Input: application usernames and selections arrive through the preference port.
 *   <li>Action: copy and validate selections against the categories supplied by account settings.
 *   <li>Output: profile replacements go to the existing profile port; callers receive snapshots.
 * </ul>
 *
 * <p>SOLID: dependency inversion keeps this compatibility layer dependent on application ports.
 * Pattern: Adapter reuses the team's storage instead of maintaining a competing account backend.
 * The shared storage persists selected preferences only and retains its existing CSV format.
 */
public final class TriggerPreferencesAdapter implements TriggerPreferencesDataAccessInterface {
  private final TriggerProfileDataAccessInterface profiles;

  /**
   * Connects the compatibility port to the application's shared account-settings provider.
   *
   * <ul>
   *   <li>Input: the composition root supplies its existing profile data-access port.
   *   <li>Action: retain the injected dependency without opening another storage location.
   *   <li>Output: subsequent preference calls use that same provider.
   * </ul>
   *
   * <p>SOLID: dependency inversion permits a file provider or test double through the same port.
   * Pattern: Adapter.
   *
   * @param profiles the account-settings provider already used by the application
   */
  public TriggerPreferencesAdapter(TriggerProfileDataAccessInterface profiles) {
    this.profiles = Objects.requireNonNull(profiles);
  }

  /**
   * Returns independent selections without exposing a mutable account profile.
   *
   * <ul>
   *   <li>Input: a caller supplies an existing application username.
   *   <li>Action: copy its profile and sort preference snapshots by category identifier.
   *   <li>Output: an immutable list returns to the caller; individual values are independent
   *       copies.
   * </ul>
   *
   * <p>SOLID: single responsibility confines this method to translating a read request. Pattern:
   * Adapter.
   *
   * @param username account whose selections are requested
   * @return immutable list of copied preferences, including unsaved deselections still in memory
   */
  @Override
  public synchronized List<TriggerPreference> getPreferences(String username) {
    final List<TriggerPreference> preferences = new ArrayList<>();
    snapshot(username)
        .getPreferences()
        .values()
        .forEach(preference -> preferences.add(new TriggerPreference(preference)));
    preferences.sort(Comparator.comparing(preference -> preference.getCategory().getName()));
    return List.copyOf(preferences);
  }

  /**
   * Replaces preferences through the existing settings provider after complete validation.
   *
   * <ul>
   *   <li>Input: a caller supplies an existing username and its complete replacement selections.
   *   <li>Action: reject unsupported or duplicate categories, then replace a copied profile's map.
   *   <li>Output: the shared profile port saves the replacement using its own persistence contract.
   * </ul>
   *
   * <p>SOLID: open/closed adds the movie port without modifying the existing account DAO. Pattern:
   * Adapter. Deselected entries are retained in the provider's memory but omitted from its CSV.
   *
   * @param username existing account to update
   * @param preferences complete replacement; an empty list clears selected preferences
   * @throws IllegalArgumentException if an account or selection is invalid
   * @throws IllegalStateException if the existing provider cannot save the replacement
   */
  @Override
  public synchronized void savePreferences(String username, List<TriggerPreference> preferences) {
    final TriggerProfile replacement = snapshot(username);
    if (preferences == null) {
      throw new IllegalArgumentException("Preferences cannot be null.");
    }
    final Map<TriggerCategory, TriggerPreference> selections = new LinkedHashMap<>();
    for (TriggerPreference preference : preferences) {
      if (preference == null) {
        throw new IllegalArgumentException("A preference is required.");
      }
      final TriggerCategory category = supportedCategory(preference.getCategory());
      final TriggerPreference copy =
          new TriggerPreference(
              category, preference.getSeverityThreshold(), preference.getWarningResponse());
      if (preference.isSelected()) {
        copy.selected();
      }
      if (selections.putIfAbsent(category, copy) != null) {
        throw new IllegalArgumentException("Trigger categories cannot be duplicated.");
      }
    }
    replacement.setPreferences(selections);
    try {
      profiles.saveTriggerProfile(username, replacement);
    } catch (TriggerProfileDataAccessException error) {
      throw new IllegalStateException("Cannot save trigger preferences.", error);
    }
  }

  /**
   * Adds a category or replaces that category's existing settings.
   *
   * <ul>
   *   <li>Input: a caller supplies an existing username and one supported preference.
   *   <li>Action: combine the copied current collection with that replacement category.
   *   <li>Output: the complete validated collection goes to {@link #savePreferences}.
   * </ul>
   *
   * <p>SOLID: single responsibility limits this operation to insert/update semantics. Pattern:
   * Adapter.
   *
   * @param username existing account to update
   * @param preference supported category settings to insert or replace
   */
  @Override
  public synchronized void addPreference(String username, TriggerPreference preference) {
    if (preference == null) {
      throw new IllegalArgumentException("A preference is required.");
    }
    final TriggerCategory category = supportedCategory(preference.getCategory());
    final List<TriggerPreference> replacement = new ArrayList<>(getPreferences(username));
    replacement.removeIf(existing -> existing.getCategory().equals(category));
    replacement.add(preference);
    savePreferences(username, replacement);
  }

  /**
   * Removes one supported category, leaving other accounts and categories unchanged.
   *
   * <ul>
   *   <li>Input: a caller supplies an existing username and a supported trigger category.
   *   <li>Action: remove that category from a copied list; absence is harmless.
   *   <li>Output: the remaining collection goes to {@link #savePreferences}.
   * </ul>
   *
   * <p>SOLID: single responsibility limits this operation to removal semantics. Pattern: Adapter.
   *
   * @param username existing account to update
   * @param category supported category to remove
   */
  @Override
  public synchronized void removePreference(String username, TriggerCategory category) {
    final TriggerCategory supported = supportedCategory(category);
    final List<TriggerPreference> replacement = new ArrayList<>(getPreferences(username));
    replacement.removeIf(preference -> preference.getCategory().equals(supported));
    savePreferences(username, replacement);
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a public preference operation supplies its username.
   *   <li>Action: validate the name and copy the profile supplied by the existing port.
   *   <li>Output: a detached profile returns to that operation.
   * </ul>
   *
   * <p>SOLID: single responsibility centralizes snapshot creation. Pattern: Adapter support.
   */
  private TriggerProfile snapshot(String username) {
    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException("An existing account is required.");
    }
    final TriggerProfile profile = profiles.getTriggerProfile(username);
    if (profile == null) {
      throw new IllegalArgumentException("An existing account is required.");
    }
    return new TriggerProfile(profile);
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a write operation supplies a category from its preference argument.
   *   <li>Action: match its identifier against the settings provider's available categories.
   *   <li>Output: the provider's canonical category returns to the write operation.
   * </ul>
   *
   * <p>SOLID: single responsibility keeps category validation consistent. Pattern: Adapter support.
   */
  private TriggerCategory supportedCategory(TriggerCategory category) {
    if (category == null || category.getName() == null || category.getName().isBlank()) {
      throw new IllegalArgumentException("A supported trigger category is required.");
    }
    for (TriggerCategory available : profiles.getAvailableTriggerCategories()) {
      if (available.getName().equals(category.getName())) {
        return available;
      }
    }
    throw new IllegalArgumentException(
        "The trigger category is not supported by account settings.");
  }
}
