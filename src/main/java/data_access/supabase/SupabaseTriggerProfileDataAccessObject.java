package data_access.supabase;

import entity.TriggerCategory;
import entity.TriggerCategoryCatalog;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.SeverityThreshold;
import entity.WarningResponse;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.json.JSONArray;
import org.json.JSONObject;

import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessException;

public class SupabaseTriggerProfileDataAccessObject implements TriggerProfileDataAccessInterface {
    private final SupabaseHttpClient httpClient;
    private final SupabaseAuthDataAccessObject authDataAccessObject;
    private final SupabaseProfileDataAccessObject profileDataAccessObject;
    private final SupabaseChangePasswordUserDataAccessObject changePasswordDataAccessObject;

    public SupabaseTriggerProfileDataAccessObject(
            SupabaseHttpClient httpClient,
            SupabaseAuthDataAccessObject authDataAccessObject,
            SupabaseChangePasswordUserDataAccessObject changePasswordDataAccessObject) {

        this.httpClient = Objects.requireNonNull(httpClient);
        this.authDataAccessObject = Objects.requireNonNull(authDataAccessObject);
        this.changePasswordDataAccessObject = Objects.requireNonNull(changePasswordDataAccessObject);
        this.profileDataAccessObject = new SupabaseProfileDataAccessObject(httpClient, authDataAccessObject);
    }

    @Override
    public String getCurrentUsername() {
        final SupabaseSession session = authDataAccessObject.getCurrentSession();
        return session == null ? null : session.getUsername();
    }

    @Override
    public List<TriggerCategory> getAvailableTriggerCategories() {
        final SupabaseSession session = authDataAccessObject.getCurrentSession();
        if (session == null) {
            return TriggerCategoryCatalog.all();
        }
        try {
            final HttpResponse<String> response = httpClient.request(
                    "GET",
                    "rest/v1/community_trigger_categories"
                            + "?select=name,display_name,description&order=name",
                    session.getAccessToken(),
                    null,
                    null);
            checkResponse(response, "load trigger categories");
            final JSONArray rows = new JSONArray(response.body());
            final List<TriggerCategory> databaseCategories = new ArrayList<>();
            for (int index = 0; index < rows.length(); index++) {
                final JSONObject row = rows.getJSONObject(index);
                databaseCategories.add(new TriggerCategory(
                        row.getString("name"),
                        row.getString("display_name"),
                        row.isNull("description") ? null : row.getString("description")));
            }
            return TriggerCategoryCatalog.replaceFromDatabase(databaseCategories);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not connect to Supabase while loading trigger categories.",
                    exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Loading trigger categories was interrupted.", exception);
        }
    }

    @Override
    public TriggerProfile getTriggerProfile(String username) {
        final SupabaseSession session = requireSession(username);
        try {
            final HttpResponse<String> response = httpClient.request(
                    "GET",
                    "rest/v1/trigger_preferences"
                            + "?user_id=eq." + session.getUserId()
                            + "&select=*",
                    session.getAccessToken(),
                    null,
                    null
            );

            checkResponse(response, "load");

            final JSONArray rows = new JSONArray(response.body());
            final TriggerProfile profile = new TriggerProfile();
            final List<TriggerCategory> availableCategories = getAvailableTriggerCategories();

            for (int i = 0; i < rows.length(); i++) {
                final JSONObject row = rows.getJSONObject(i);

                final String categoryName = row.getString("category");
                final TriggerCategory category =
                        findCategory(categoryName, availableCategories);

                if (category == null) {
                    continue;
                }

                final SeverityThreshold severity =
                        severityFromDatabase(
                                row.getInt("severity_threshold"));

                final String warningValue =
                        row.optString("warning_response", "");

                if (warningValue.isEmpty()) {
                    continue;
                }

                final WarningResponse warning =
                        WarningResponse.valueOf(warningValue);

                final TriggerPreference preference =
                        new TriggerPreference(category, severity, warning);

                if (row.optBoolean("is_selected", false)) {
                    preference.selected();
                }

                profile.addPreference(category, preference);
            }

            return profile;
        }
        catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not connect to Supabase while loading preferences.",
                    exception
            );
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Loading preferences was interrupted.",
                    exception
            );
        }
    }

    @Override
    public void saveTriggerProfile(
            String username,
            TriggerProfile triggerProfile)
            throws TriggerProfileDataAccessException {

        if (triggerProfile == null) {
            throw new TriggerProfileDataAccessException(
                    "Trigger profile cannot be null.");
        }

        final SupabaseSession session;

        try {
            session = requireSession(username);
        }
        catch (IllegalStateException exception) {
            throw new TriggerProfileDataAccessException(
                    "You must be logged in to save trigger preferences.");
        }

        try {
            final JSONArray rows = new JSONArray();

            for (TriggerPreference preference
                    : triggerProfile.getPreferences().values()) {

                if (!preference.isSelected()) {
                    continue;
                }

                final JSONObject row = new JSONObject()
                        .put("user_id", session.getUserId())
                        .put("category",
                                preference.getCategory().getName())
                        .put("severity_threshold",
                                severityToDatabase(
                                        preference.getSeverityThreshold()))
                        .put("warning_response",
                                preference.getWarningResponse().name())
                        .put("is_selected", true);

                rows.put(row);
            }

            // Delete the user's previous preferences.
            final HttpResponse<String> deleteResponse =
                    httpClient.request(
                            "DELETE",
                            "rest/v1/trigger_preferences"
                                    + "?user_id=eq." + session.getUserId(),
                            session.getAccessToken(),
                            null,
                            null
                    );

            checkResponse(deleteResponse, "delete");

            // Insert the newly selected preferences.
            if (rows.length() > 0) {
                final HttpResponse<String> insertResponse =
                        httpClient.request(
                                "POST",
                                "rest/v1/trigger_preferences",
                                session.getAccessToken(),
                                rows.toString(),
                                "return=minimal"
                        );

                checkResponse(insertResponse, "save");
            }
        }
        catch (IOException exception) {
            throw new TriggerProfileDataAccessException(
                    "Could not connect to Supabase while saving preferences.");
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TriggerProfileDataAccessException(
                    "Saving trigger preferences was interrupted.");
        }
        catch (IllegalStateException exception) {
            throw new TriggerProfileDataAccessException(
                    "Could not save trigger preferences: "
                            + exception.getMessage());
        }
    }

    @Override
    public void saveAccountSettings(
            String currentUsername,
            String newUsername,
            String newPassword,
            String selectedProfilePicturePath,
            TriggerProfile triggerProfile)
            throws TriggerProfileDataAccessException {

        final SupabaseSession session;

        try {
            session = requireSession(currentUsername);
        }
        catch (IllegalStateException exception) {
            throw new TriggerProfileDataAccessException(
                    "You must be logged in to update account settings.");
        }

        // 1. Check whether the new username is already taken.
        if (newUsername != null
                && !newUsername.trim().isEmpty()
                && !newUsername.trim().equalsIgnoreCase(currentUsername)) {

            try {
                if (profileDataAccessObject.usernameExists(
                        newUsername.trim())) {

                    throw new TriggerProfileDataAccessException(
                            "That username already exists. Please enter another username."
                    );
                }
            }
            catch (IOException exception) {
                throw new TriggerProfileDataAccessException(
                        "Could not check username availability. Please try again."
                );
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new TriggerProfileDataAccessException(
                        "Username availability check was interrupted."
                );
            }
        }

        // 2. Save trigger preferences.
        saveTriggerProfile(currentUsername, triggerProfile);

        // 3. Update username only if it has changed.
        if (newUsername != null
                && !newUsername.trim().isEmpty()
                && !newUsername.trim().equals(session.getUsername())) {

            try {
                profileDataAccessObject.updateUsername(
                        session,
                        newUsername.trim()
                );
            }
            catch (IOException exception) {
                throw new TriggerProfileDataAccessException(
                        "Could not connect to Supabase while updating username.");
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();

                throw new TriggerProfileDataAccessException(
                        "Username update was interrupted.");
            }
            catch (IllegalStateException exception) {
                throw new TriggerProfileDataAccessException(
                        "Could not update username: "
                                + exception.getMessage());
            }
        }

        // 4. Update password only if the user entered a different one.
        if (newPassword != null && !newPassword.isBlank()) {
            try {
                boolean isSamePassword =
                        authDataAccessObject.isCurrentPassword(newPassword);

                if (!isSamePassword) {
                    changePasswordDataAccessObject.changePassword(newPassword);
                }
            }
            catch (RuntimeException exception) {
                throw new TriggerProfileDataAccessException(
                        "Could not update password: "
                                + exception.getMessage());
            }
        }
    }

    private TriggerCategory findCategory(String name, List<TriggerCategory> categories) {
        for (TriggerCategory category : categories) {
            if (category.getName().equalsIgnoreCase(name)) {
                return category;
            }
        }

        return null;
    }

    private SeverityThreshold severityFromDatabase(int value) {
        switch (value) {
            case 0:
                return SeverityThreshold.LOW;
            case 1:
                return SeverityThreshold.MEDIUM;
            case 2:
                return SeverityThreshold.HIGH;
            default:
                throw new IllegalArgumentException(
                        "Unknown severity threshold: " + value);
        }
    }

    private int severityToDatabase(SeverityThreshold severity) {
        if (severity == null) {
            throw new IllegalArgumentException(
                    "Severity threshold cannot be null.");
        }

        switch (severity) {
            case LOW:
                return 0;
            case MEDIUM:
                return 1;
            case HIGH:
                return 2;
            default:
                throw new IllegalArgumentException("Unsupported severity threshold.");
        }
    }

    private void checkResponse(HttpResponse<String> response, String operation) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Could not " + operation + " trigger preferences. HTTP " + response.statusCode() + ": " + response.body());
        }
    }

    private SupabaseSession requireSession(String username) {
        final SupabaseSession session = authDataAccessObject.getCurrentSession();
        if (session == null || username == null || !session.getUsername().equals(username)) {
            throw new IllegalStateException("You must be logged in to access these preferences.");
        }
        return session;
    }
}
