package use_case.account;

import entity.TriggerCategory;
import entity.TriggerPreference;
import java.util.List;

/** Persistence contract that account-settings use cases can use without knowing about CSV files. */
public interface TriggerPreferencesDataAccessInterface {
  /**
   * Reads one existing user's saved selections.
   *
   * @param username the application user whose settings are requested
   * @return an immutable snapshot; empty when this user has no saved selections
   * @throws IllegalArgumentException when the account does not exist
   * @throws IllegalStateException when the storage operation fails
   */
  List<TriggerPreference> getPreferences(String username);

  /**
   * Replaces all selections atomically; an empty list deliberately clears them.
   *
   * @param username the existing application user
   * @param preferences the complete validated replacement, with unique category IDs and explicit
   *     selection states
   * @throws IllegalArgumentException when the account or selection is invalid
   * @throws IllegalStateException when the replacement cannot be committed
   */
  void savePreferences(String username, List<TriggerPreference> preferences);

  /**
   * Adds a selection, or replaces settings when its category is already selected.
   *
   * @param username the existing application user
   * @param preference the selection to insert or update; enum settings and isSelected() are
   *     retained
   */
  void addPreference(String username, TriggerPreference preference);

  /**
   * Removes a selected category; removing an unselected category is harmless.
   *
   * @param username the existing application user
   * @param category the category to remove
   */
  void removePreference(String username, TriggerCategory category);
}
