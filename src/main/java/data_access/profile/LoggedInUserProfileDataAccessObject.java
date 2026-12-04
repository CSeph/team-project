package data_access.profile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import data_access.supabase.SupabaseAuthDataAccessObject;
import data_access.supabase.SupabaseSession;

import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.movie.Movie;

import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.mainpage_overview.OverviewDataAccessInterface;

/**
 * Profile data for whoever is logged in right now.
 *
 * The username comes from the Supabase authentication session.
 * Trigger preferences, reviews, and saved movies still use their
 * existing data sources until those features are migrated.
 */
public class LoggedInUserProfileDataAccessObject
        implements OverviewDataAccessInterface {

    private final SupabaseAuthDataAccessObject accounts;
    private final TriggerProfileDataAccessInterface triggerProfiles;
    private final OverviewDataAccessInterface profileData;

    /**
     * Creates the data access object.
     *
     * @param accounts Supabase authentication and session storage
     * @param triggerProfiles source of saved trigger preferences
     * @param profileData source of reviews and saved movies
     */
    public LoggedInUserProfileDataAccessObject(
            SupabaseAuthDataAccessObject accounts,
            TriggerProfileDataAccessInterface triggerProfiles,
            OverviewDataAccessInterface profileData) {

        this.accounts = accounts;
        this.triggerProfiles = triggerProfiles;
        this.profileData = profileData;
    }

    /**
     * Gets the username from the current Supabase session.
     *
     * @return the current username, or null if nobody is logged in
     */
    @Override
    public String getCurrentUsername() {

        final SupabaseSession session = accounts.getCurrentSession();

        if (session == null) {
            return null;
        }

        return session.getUsername();
    }

    /**
     * Gets the selected trigger preference summaries.
     *
     * @param username current username
     * @return readable preference summaries
     */
    @Override
    public List<String> getTriggerPreferenceSummaries(String username) {

        if (triggerProfiles == null) {
            return profileData.getTriggerPreferenceSummaries(username);
        }

        final TriggerProfile profile;

        try {
            profile = triggerProfiles.getTriggerProfile(username);
        }
        catch (IllegalArgumentException exception) {
            // A new user may not have created trigger preferences yet.
            return new ArrayList<>();
        }

        final List<TriggerPreference> chosen = new ArrayList<>();

        if (profile != null) {
            for (TriggerPreference preference
                    : profile.getPreferences().values()) {

                if (preference.isSelected()) {
                    chosen.add(preference);
                }
            }
        }

        chosen.sort(Comparator.comparing(preference ->
                preference.getCategory().getDisplayName()));

        final List<String> summaries = new ArrayList<>();

        for (TriggerPreference preference : chosen) {
            summaries.add(summarize(preference));
        }

        return summaries;
    }

    /**
     * Gets the user's reviews.
     *
     * @param username current username
     * @return reviews
     */
    @Override
    public List<String> getReviews(String username) {
        return profileData.getReviews(username);
    }

    /**
     * Gets the user's saved movies.
     *
     * @param username current username
     * @return saved movies
     */
    @Override
    public List<Movie> getSavedMovies(String username) {
        return profileData.getSavedMovies(username);
    }

    /**
     * Turns one preference into a readable summary.
     *
     * @param preference the saved preference
     * @return a readable one-line summary
     */
    private static String summarize(TriggerPreference preference) {

        return preference.getCategory().getDisplayName() + ": "
                + readable(preference.getSeverityThreshold())
                + " threshold, "
                + readable(preference.getWarningResponse())
                .toLowerCase(Locale.ROOT);
    }

    /**
     * Converts an enum value into readable text.
     *
     * @param value enum value
     * @return readable text
     */
    private static String readable(Enum<?> value) {

        final String words = value.name()
                .replace('_', ' ')
                .toLowerCase(Locale.ROOT);

        return Character.toUpperCase(words.charAt(0))
                + words.substring(1);
    }
}