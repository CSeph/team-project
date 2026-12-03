package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import entity.account.User;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.mainpage_overview.ProfileDataAccessException;

class LoggedInUserProfileDataAccessObjectTest {

    private final Map<String, TriggerProfile> saved = new HashMap<>();

    private final LoggedInUserProfileDataAccessObject dao = new LoggedInUserProfileDataAccessObject(
            new FakeAccounts(), new FakeTriggerProfiles(), InMemoryProfileDataAccessObject.withSampleUser());

    @Test
    void showsTheSavedPreferencesNotTheSampleOnes() {
        final TriggerProfile profile = new TriggerProfile();
        profile.addPreference(category("violence", "Violence"),
                chosen("violence", "Violence", SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING));
        profile.addPreference(category("clowns", "Clowns"),
                chosen("clowns", "Clowns", SeverityThreshold.HIGH, WarningResponse.SKIP_CONTENT));
        saved.put("seph", profile);

        assertEquals(List.of("Clowns: High threshold, skip content",
                        "Violence: Medium threshold, show warning"),
                dao.getTriggerPreferenceSummaries("seph"));
    }

    @Test
    void unselectedPreferencesAreLeftOut() {
        final TriggerProfile profile = new TriggerProfile();
        profile.addPreference(category("heights", "Heights"), new TriggerPreference(
                category("heights", "Heights"), SeverityThreshold.LOW, WarningResponse.MUTE_CONTENT));
        saved.put("seph", profile);

        assertTrue(dao.getTriggerPreferenceSummaries("seph").isEmpty());
    }

    @Test
    void unknownUserBecomesAProfileLoadFailure() {
        assertThrows(ProfileDataAccessException.class, () -> dao.getTriggerPreferenceSummaries("nobody"));
    }

    @Test
    void oldTwoArgumentVersionStillReadsTheOtherSource() {
        final LoggedInUserProfileDataAccessObject old = new LoggedInUserProfileDataAccessObject(
                new FakeAccounts(), InMemoryProfileDataAccessObject.withSampleUser());

        assertEquals(InMemoryProfileDataAccessObject.withSampleUser().getTriggerPreferenceSummaries("seph"),
                old.getTriggerPreferenceSummaries("seph"));
    }

    private static TriggerCategory category(String name, String displayName) {
        return new TriggerCategory(name, displayName);
    }

    private static TriggerPreference chosen(String name, String displayName,
                                            SeverityThreshold threshold, WarningResponse response) {
        final TriggerPreference preference = new TriggerPreference(category(name, displayName), threshold, response);
        preference.selected();
        return preference;
    }

    private static final class FakeAccounts implements LoginUserDataAccessInterface {
        @Override
        public boolean existsByName(String username) {
            return true;
        }

        @Override
        public void save(User user) {
        }

        @Override
        public User get(String username) {
            return null;
        }

        @Override
        public void setCurrentUsername(String name) {
        }

        @Override
        public String getCurrentUsername() {
            return "seph";
        }
    }

    private final class FakeTriggerProfiles implements TriggerProfileDataAccessInterface {
        @Override
        public String getCurrentUsername() {
            return "seph";
        }

        @Override
        public List<TriggerCategory> getAvailableTriggerCategories() {
            return List.of();
        }

        @Override
        public TriggerProfile getTriggerProfile(String username) {
            if (!saved.containsKey(username)) {
                throw new IllegalArgumentException("User does not exist.");
            }
            return saved.get(username);
        }

        @Override
        public void saveTriggerProfile(String username, TriggerProfile triggerProfile) {
            saved.put(username, triggerProfile);
        }

        @Override
        public void saveAccountSettings(String currentUsername, String newUsername, String newPassword,
                                        String selectedProfilePicturePath, TriggerProfile triggerProfile) {
        }
    }
}