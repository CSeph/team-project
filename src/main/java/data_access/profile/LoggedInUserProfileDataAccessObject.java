package data_access.profile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.movie.Movie;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.mainpage_overview.OverviewDataAccessInterface;
import use_case.mainpage_overview.ProfileDataAccessException;

/**
 * Profile data for whoever is logged in right now.
 *
 * <p>The username comes from the login storage and the trigger preferences come from the
 * same storage the Manage Preferences screen saves to, so the profile always shows what the
 * user actually picked. Reviews and saved movies are still delegated to another source
 * until those features have real storage.</p>
 */
public class LoggedInUserProfileDataAccessObject implements OverviewDataAccessInterface {

    private final LoginUserDataAccessInterface accounts;
    private final TriggerProfileDataAccessInterface triggerProfiles;
    private final OverviewDataAccessInterface profileData;

    /**
     * Creates the data access object that takes everything, preferences included, from
     * {@code profileData}. Kept so older callers and tests keep working.
     *
     * @param accounts    tells us who is logged in
     * @param profileData source for preferences, reviews and saved movies
     */
    public LoggedInUserProfileDataAccessObject(LoginUserDataAccessInterface accounts,
                                               OverviewDataAccessInterface profileData) {
        this(accounts, null, profileData);
    }

    /**
     * Creates the data access object.
     *
     * @param accounts        tells us who is logged in
     * @param triggerProfiles the saved trigger preferences (Manage Preferences storage)
     * @param profileData     source for reviews and saved movies
     */
    public LoggedInUserProfileDataAccessObject(LoginUserDataAccessInterface accounts,
                                               TriggerProfileDataAccessInterface triggerProfiles,
                                               OverviewDataAccessInterface profileData) {
        this.accounts = accounts;
        this.triggerProfiles = triggerProfiles;
        this.profileData = profileData;
    }

    @Override
    public String getCurrentUsername() {
        return accounts.getCurrentUsername();
    }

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
            throw new ProfileDataAccessException("No saved profile for " + username);
        }

        final List<TriggerPreference> chosen = new ArrayList<>();
        if (profile != null) {
            for (TriggerPreference preference : profile.getPreferences().values()) {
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

    @Override
    public List<String> getReviews(String username) {
        return profileData.getReviews(username);
    }

    @Override
    public List<Movie> getSavedMovies(String username) {
        return profileData.getSavedMovies(username);
    }

    /**
     * Turns one preference into a line such as "Violence: Medium threshold, show warning".
     *
     * @param preference the saved preference
     * @return a readable one-line summary
     */
    private static String summarize(TriggerPreference preference) {
        return preference.getCategory().getDisplayName() + ": "
                + readable(preference.getSeverityThreshold()) + " threshold, "
                + readable(preference.getWarningResponse()).toLowerCase(Locale.ROOT);
    }

    private static String readable(Enum<?> value) {
        final String words = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}