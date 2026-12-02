package use_case.account;

import entity.TriggerCategory;
import entity.TriggerPreference;
import java.util.List;

/**
 * Compatibility boundary for clients of the original preference API.
 *
 * <ul>
 *   <li>Input: a username and supported categories from account-demo clients.
 *   <li>Action: describes preference reads and edits without prescribing a CSV schema.
 *   <li>Output: snapshots or edits are translated to the shared settings port by an adapter.
 * </ul>
 *
 * <p>SOLID: ISP keeps preference clients independent of profile pictures and account renaming.
 * Pattern: Adapter uses this target interface to bridge the shared settings contract.
 */
public interface TriggerPreferencesDataAccessInterface {
  /**
   * Reads one existing user's saved selections.
   *
   * <ul>
   *   <li>Input: an existing username supplied by an account client.
   *   <li>Action: reads independent preference snapshots.
   *   <li>Output: the selected preferences return to that client.
   * </ul>
   *
   * <p>SOLID: DIP hides the shared persistence implementation. Pattern: Adapter target operation.
   *
   * @param username the application user whose settings are requested
   * @return an immutable snapshot; empty when this user has no saved selections
   * @throws IllegalArgumentException when the account does not exist
   * @throws IllegalStateException when the storage operation fails
   */
  List<TriggerPreference> getPreferences(String username);

  /**
   * Replaces selections through the shared account-settings implementation.
   *
   * <ul>
   *   <li>Input: supported preference categories supplied by an account client.
   *   <li>Action: delegates replacement; an empty list clears saved selections.
   *   <li>Output: the shared settings store persists selected entries.
   * </ul>
   *
   * <p>SOLID: DIP leaves write mechanics to the settings port. Pattern: Adapter target operation.
   *
   * @param username the existing application user
   * @param preferences the complete validated replacement, with unique category IDs and explicit
   *     selection states; the shared store persists selected entries only
   * @throws IllegalArgumentException when the account or selection is invalid
   * @throws IllegalStateException when the replacement cannot be committed
   */
  void savePreferences(String username, List<TriggerPreference> preferences);

  /**
   * Adds a selection, or replaces settings when its category is already selected.
   *
   * <ul>
   *   <li>Input: an existing username and supported preference from the account client.
   *   <li>Action: inserts or updates that category through the replacement operation.
   *   <li>Output: the settings store receives the updated selections.
   * </ul>
   *
   * <p>SOLID: ISP exposes a focused preference edit. Pattern: Adapter target operation.
   *
   * @param username the existing application user
   * @param preference the selection to insert or update; enum settings and isSelected() are
   *     retained
   */
  void addPreference(String username, TriggerPreference preference);

  /**
   * Removes a selected category; removing an unselected category is harmless.
   *
   * <ul>
   *   <li>Input: an existing username and supported category from the account client.
   *   <li>Action: excludes the category from the replacement selections.
   *   <li>Output: the shared settings store persists the remaining selections.
   * </ul>
   *
   * <p>SOLID: ISP exposes a focused preference edit. Pattern: Adapter target operation.
   *
   * @param username the existing application user
   * @param category the category to remove
   */
  void removePreference(String username, TriggerCategory category);
}
