package entity;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/** Represents a User's Trigger Profile Account. */
public final class TriggerProfile {
  /** The date and time the trigger profile was created by the user. */
  private final LocalDateTime accountCreated;

  /** The number of likes associated with the user's reviews. */
  private int numLikes;

  /** The number of media the user has rated. */
  private int numMovieRatings;

  /** Mapping each trigger category to its corresponding user preference. */
  private final Map<TriggerCategory, TriggerPreference> preferences;

  /** Create a new trigger profile with the current creation date. */
  public TriggerProfile() {
    this.accountCreated = LocalDateTime.now();
    this.numLikes = 0;
    this.numMovieRatings = 0;
    this.preferences = new HashMap<>();
  }

  /**
   * Creates a copy of an existing trigger profile.
   *
   * @param original The original copy of the user's trigger profile.
   */
  public TriggerProfile(TriggerProfile original) {
    this.accountCreated = original.getAccountCreated();
    this.numLikes = original.getNumLikes();
    this.numMovieRatings = original.getNumMovieRatings();
    this.preferences = new HashMap<>();

    for (Map.Entry<TriggerCategory, TriggerPreference> entry :
        original.getPreferences().entrySet()) {
      TriggerPreference copiedPreference = new TriggerPreference(entry.getValue());
      this.preferences.put(entry.getKey(), copiedPreference);
    }
  }

  // Getters
  public LocalDateTime getAccountCreated() {
    return accountCreated;
  }

  public int getNumLikes() {
    return numLikes;
  }

  public int getNumMovieRatings() {
    return numMovieRatings;
  }

  /** Returns the preference associated with the requested trigger category, or null if absent. */
  public TriggerPreference getPreference(TriggerCategory category) {
    return preferences.get(category);
  }

  public Map<TriggerCategory, TriggerPreference> getPreferences() {
    return new HashMap<>(preferences);
  }

  // Setters
  /** Replaces the profile preferences with copies of the supplied settings entries. */
  public void setPreferences(Map<TriggerCategory, TriggerPreference> newPreferences) {
    preferences.clear();
    for (Map.Entry<TriggerCategory, TriggerPreference> entry : newPreferences.entrySet()) {
      preferences.put(entry.getKey(), new TriggerPreference(entry.getValue()));
    }
  }

  /** Removes the selection associated with the supplied category. */
  public void removePreference(TriggerCategory category) {
    preferences.remove(category);
  }

  /** Stores a preference under the supplied category for later profile retrieval. */
  public void addPreference(TriggerCategory category, TriggerPreference preference) {
    preferences.put(category, preference);
  }

  // Potentially Delete if no use
  /** Reports whether this profile contains the requested trigger category. */
  public boolean hasPreference(TriggerCategory category) {
    return preferences.containsKey(category);
  }

  /** Increments the accumulated likes associated with the profile. */
  public void increaseLikes() {
    this.numLikes += 1;
  }

  /** Adds the supplied count to the profile's accumulated movie ratings. */
  public void increaseMovieRatings(int numMovieRatings) {
    this.numMovieRatings += numMovieRatings;
  }
}
