package entity;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** An account profile containing creation time, counters, and category preferences. */
public final class TriggerProfile {
  private final LocalDateTime accountCreated;
  private int numLikes;
  private int numMovieRatings;
  private final Map<TriggerCategory, TriggerPreference> preferences;

  /** Creates a new profile with no ratings or preferences. */
  public TriggerProfile() {
    this(LocalDateTime.now(), 0, 0);
  }

  /**
   * Restores profile statistics from a persistence adapter.
   *
   * @param accountCreated original creation time
   * @param numLikes saved like count
   * @param numMovieRatings saved rating count
   */
  public TriggerProfile(LocalDateTime accountCreated, int numLikes, int numMovieRatings) {
    this.accountCreated = Objects.requireNonNull(accountCreated, "Creation time is required.");
    if (numLikes < 0 || numMovieRatings < 0) {
      throw new IllegalArgumentException("Profile counts cannot be negative.");
    }
    this.numLikes = numLikes;
    this.numMovieRatings = numMovieRatings;
    this.preferences = new HashMap<>();
  }

  public LocalDateTime getAccountCreated() {
    return accountCreated;
  }

  public int getNumLikes() {
    return numLikes;
  }

  /** Increments the number of recorded profile likes. */
  public void increaseLikes() {
    this.numLikes += 1;
  }

  public int getNumMovieRatings() {
    return numMovieRatings;
  }

  /**
   * Records one additional movie rating using the existing counter behavior.
   *
   * @param numMovieRatings legacy parameter retained for compatibility; the counter is increased by
   *     one
   */
  public void increaseMovieRatings(int numMovieRatings) {
    this.numMovieRatings += 1;
  }

  /**
   * Looks up the preference associated with the supplied category.
   *
   * @param category trigger category associated with this preference
   * @return the stored preference, or null when this category has no preference
   */
  public TriggerPreference getPreference(TriggerCategory category) {
    return preferences.get(category);
  }

  /**
   * Removes the preference associated with the supplied category.
   *
   * @param category trigger category associated with this preference
   */
  public void removePreference(TriggerCategory category) {
    preferences.remove(category);
  }

  /**
   * Stores or replaces the preference associated with the supplied category.
   *
   * @param category trigger category associated with this preference
   * @param preference preference to store for this category
   */
  public void addPreference(TriggerCategory category, TriggerPreference preference) {
    preferences.put(category, preference);
  }

  public Map<TriggerCategory, TriggerPreference> getPreferences() {
    return new HashMap<>(preferences);
  }

  /**
   * Checks whether a preference exists for the supplied category.
   *
   * @param category trigger category associated with this preference
   * @return whether this category is present in the profile
   */
  public boolean hasPreference(TriggerCategory category) {
    return preferences.containsKey(category);
  }
}
