package entity;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a User's Trigger Profile Account.
 */
public final class TriggerProfile {
    /** The date and time the trigger profile was created by the user. */
    private final LocalDateTime accountCreated;

    /** The number of likes associated with the user's reviews. */
    private int numLikes;

    /** The number of media the user has rated. */
    private int numMovieRatings;

    /** Mapping each trigger category to its corresponding user preference. */
    private final Map<TriggerCategory, TriggerPreference> preferences;

    /**
     * Create a new trigger profile with the current creation date.
     */
    public TriggerProfile() {
        this.accountCreated = LocalDateTime.now();
        this.numLikes = 0;
        this.numMovieRatings = 0;
        this.preferences = new HashMap<>();
    }

    /**
     * Creates a copy of an existing trigger profile.
     * @param original The original copy of the user's trigger profile.
     */
    public TriggerProfile(TriggerProfile original) {
        this.accountCreated = original.getAccountCreated();
        this.numLikes = original.getNumLikes();
        this.numMovieRatings = original.getNumMovieRatings();
        this.preferences = new HashMap<>();

        for (Map.Entry<TriggerCategory, TriggerPreference> entry
                : original.getPreferences().entrySet()) {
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

    public TriggerPreference getPreference(TriggerCategory category) {
        return preferences.get(category);
    }


    public Map<TriggerCategory, TriggerPreference> getPreferences() {
        return new HashMap<>(preferences);
    }

    // Setters
    public void setPreferences(Map<TriggerCategory, TriggerPreference> newPreferences) {
        preferences.clear();
        for (Map.Entry<TriggerCategory, TriggerPreference> entry : newPreferences.entrySet()) {
            preferences.put(entry.getKey(), new TriggerPreference(entry.getValue()));
        }
    }

    public void removePreference(TriggerCategory category) {
        preferences.remove(category);
    }

    public void addPreference(TriggerCategory category, TriggerPreference preference) {
        preferences.put(category, preference);
    }

    // Potentially Delete if no use
    public boolean hasPreference(TriggerCategory category) {
        return preferences.containsKey(category);
    }

    public void increaseLikes() {
        this.numLikes += 1;
    }

    public void increaseMovieRatings(int numMovieRatings) {
        this.numMovieRatings += numMovieRatings;
    }
}