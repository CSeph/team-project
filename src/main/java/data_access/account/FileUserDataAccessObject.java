package data_access.account;

import entity.TriggerPreference;
import entity.SeverityThreshold;
import entity.WarningResponse;
import entity.TriggerCategory;
import entity.TriggerProfile;
import entity.account.User;
import entity.account.UserFactory;

import use_case.account.edit_trigger_profile.TriggerProfileDataAccessException;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.account.logout.LogoutUserDataAccessInterface;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

/**
 * DAO for user data implemented using local files.
 */
public class FileUserDataAccessObject implements
        LoginUserDataAccessInterface,
        LegacyChangePasswordDataAccessInterface,
        LogoutUserDataAccessInterface,
        TriggerProfileDataAccessInterface {

    private static final String HEADER =
            "username,password,profilePicturePath";

    private static final String TRIGGER_HEADER =
            "username,trigger,severity,response";

    private final File csvFile;
    private final File triggerPreferencesFile;
    private final File profilePicturesDirectory;

    private final Map<String, Integer> headers = new LinkedHashMap<>();
    private final Map<String, User> accounts = new HashMap<>();

    private String currentUsername;

    public FileUserDataAccessObject(String csvPath, UserFactory userFactory) {

        csvFile = new File(csvPath);

        File parentDirectory =
                csvFile.getAbsoluteFile().getParentFile();

        if (!parentDirectory.exists() && !parentDirectory.mkdirs()) {
            throw new RuntimeException(
                    "Could not create account data directory.");
        }

        triggerPreferencesFile = new File(parentDirectory, "trigger_preferences.csv");

        profilePicturesDirectory = new File(parentDirectory, "profile_pictures");

        if (!profilePicturesDirectory.exists() && !profilePicturesDirectory.mkdirs()) {
            throw new RuntimeException("Could not create profile pictures directory.");
        }

        headers.put("username", 0);
        headers.put("password", 1);
        headers.put("profilePicturePath", 2);

        loadAccounts(userFactory);
        initializeTriggerPreferencesFile();
        loadTriggerPreferences();
    }

    // Loads existing accounts from the account CSV.
    private void loadAccounts(UserFactory userFactory) {
        if (!csvFile.exists() || csvFile.length() == 0) {
            save();
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(csvFile))) {
            String header = reader.readLine();
            if (!HEADER.equals(header) && !"username,password".equals(header)) {
                throw new RuntimeException("Invalid account CSV header.");
            }

            String row;
            while ((row = reader.readLine()) != null) {
                String[] col = row.split(",", -1);
                if (col.length < 2) {
                    continue;
                }

                String username = col[0];
                String password = col[1];

                User user = userFactory.create(username, password);

                if (col.length > 2 && !col[2].isEmpty()) {
                    user.setProfilePicturePath(col[2]);
                }
                accounts.put(username, user);
            }

        } catch (IOException ex) {
            throw new RuntimeException("Could not load accounts.", ex);
        }
    }

    // Creates the trigger preferences CSV if it does not exist.
    private void initializeTriggerPreferencesFile() {
        if (!triggerPreferencesFile.exists()
                || triggerPreferencesFile.length() == 0) {

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(triggerPreferencesFile))) {
                writer.write(TRIGGER_HEADER);
                writer.newLine();

            } catch (IOException ex) {
                throw new RuntimeException("Could not initialize trigger preferences file.", ex);
            }
        }
    }

    // Loads saved trigger preferences into each user's profile.
    private void loadTriggerPreferences() {
        try (BufferedReader reader = new BufferedReader(new FileReader(triggerPreferencesFile))) {
            String header = reader.readLine();

            if (!TRIGGER_HEADER.equals(header)) {
                throw new RuntimeException("Invalid trigger preferences CSV header.");
            }

            String row;
            while ((row = reader.readLine()) != null) {
                String[] col = row.split(",", -1);
                if (col.length != 4) {
                    continue;
                }

                String username = col[0];
                String triggerName = col[1];

                User user = accounts.get(username);

                if (user == null) {
                    continue;
                }

                TriggerCategory category = findTriggerCategory(triggerName);
                if (category == null) {
                    continue;
                }

                SeverityThreshold severity = SeverityThreshold.valueOf(col[2]);
                WarningResponse response = WarningResponse.valueOf(col[3]);
                TriggerPreference preference = new TriggerPreference(category, severity, response);

                preference.selected();
                user.getAccountInfo().addPreference(category, preference);
            }

        } catch (IOException | IllegalArgumentException ex) {
            throw new RuntimeException("Could not load trigger preferences.", ex);
        }
    }

    // Finds a trigger category by its internal name.
    private TriggerCategory findTriggerCategory(String triggerName) {
        for (TriggerCategory category : getAvailableTriggerCategories()) {
            if (category.getName().equals(triggerName)) {
                return category;
            }
        }
        return null;
    }

    // Saves all users' selected trigger preferences.
    private void saveTriggerPreferences() throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(triggerPreferencesFile))) {
            writer.write(TRIGGER_HEADER);
            writer.newLine();

            for (Map.Entry<String, User> account : accounts.entrySet()) {
                String username = account.getKey();
                TriggerProfile profile = account.getValue().getAccountInfo();

                for (TriggerPreference preference : profile.getPreferences().values()) {
                    if (!preference.isSelected()) {
                        continue;
                    }

                    String line = String.format("%s,%s,%s,%s", username, preference.getCategory().getName(), preference.getSeverityThreshold().name(), preference.getWarningResponse().name());
                    writer.write(line);
                    writer.newLine();
                }
            }
        }
    }

    // Saves all account details.
    private void save() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(csvFile))) {
            writer.write(HEADER);
            writer.newLine();
            for (User user : accounts.values()) {
                String picturePath = user.getProfilePicturePath() == null ? "" : user.getProfilePicturePath();
                String line = String.format("%s,%s,%s", user.getName(), user.getPassword(), picturePath);
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException ex) {
            throw new RuntimeException("Could not save account data.", ex);
        }
    }

    @Override
    public void save(User user) {

        accounts.put(user.getName(), user);
        save();
    }

    @Override
    public User get(String username) {
        return accounts.get(username);
    }

    @Override
    public void setCurrentUsername(String name) {
        currentUsername = name;
    }

    @Override
    public void authenticate(String username, String password) {
        User user = accounts.get(username);

        if (user == null || !user.getPassword().equals(password)) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        currentUsername = username;
    }

    @Override
    public String getCurrentUsername() {
        return currentUsername;
    }

    @Override
    public void logout() {

    }

    @Override
    public boolean existsByName(String identifier) {
        return accounts.containsKey(identifier);
    }

    @Override
    public void changePassword(User user) {
        User existingUser = accounts.get(user.getName());
        if (existingUser != null) {
            user.setAccountInfo(existingUser.getAccountInfo());
            user.setProfilePicturePath(existingUser.getProfilePicturePath());
        }
        accounts.put(user.getName(), user);
        save();
    }

    @Override
    public List<TriggerCategory> getAvailableTriggerCategories() {
        List<TriggerCategory> categories = new ArrayList<>();
        categories.add(new TriggerCategory("spiders", "Spiders"));
        categories.add(new TriggerCategory("blood", "Blood"));
        categories.add(new TriggerCategory("heights", "Heights"));
        categories.add(new TriggerCategory("clowns", "Clowns"));
        return categories;
    }

    @Override
    public TriggerProfile getTriggerProfile(String username) {
        User user = accounts.get(username);
        if (user == null) {
            throw new IllegalArgumentException("User does not exist.");
        }
        return user.getAccountInfo();
    }

    @Override
    public void saveTriggerProfile(String username, TriggerProfile triggerProfile) throws TriggerProfileDataAccessException {
        User user = accounts.get(username);
        if (user == null) {
            throw new TriggerProfileDataAccessException("User does not exist.");
        }

        if (triggerProfile == null) {
            throw new TriggerProfileDataAccessException("Trigger profile cannot be null.");
        }

        TriggerProfile oldProfile = user.getAccountInfo();
        try {
            user.setAccountInfo(triggerProfile);
            save();
            saveTriggerPreferences();

        } catch (IOException | RuntimeException exception) {
            user.setAccountInfo(oldProfile);
            throw new TriggerProfileDataAccessException("Could not save trigger preferences.");
        }
    }

    // Saves username, password, profile picture, and trigger preferences together.
    @Override
    public void saveAccountSettings(String currentUsername, String newUsername, String newPassword, String selectedProfilePicturePath, TriggerProfile triggerProfile) throws TriggerProfileDataAccessException {
        User user = accounts.get(currentUsername);
        if (user == null) {
            throw new TriggerProfileDataAccessException("User does not exist.");
        }

        if (newUsername == null || newUsername.trim().isEmpty()) {
            throw new TriggerProfileDataAccessException("Username cannot be empty.");
        }

        newUsername = newUsername.trim();
        if (!currentUsername.equals(newUsername) && accounts.containsKey(newUsername)) {
            throw new TriggerProfileDataAccessException("That username is already taken.");
        }

        if (triggerProfile == null) {
            throw new TriggerProfileDataAccessException("Trigger profile cannot be null.");
        }

        String oldUsername = user.getName();
        String oldPassword = user.getPassword();
        String oldPicturePath = user.getProfilePicturePath();
        TriggerProfile oldProfile = user.getAccountInfo();

        File copiedPicture = null;

        try {
            String picturePath = oldPicturePath;
            // Copy the selected picture into the application folder.
            if (selectedProfilePicturePath != null && !selectedProfilePicturePath.trim().isEmpty()) {
                File selectedFile = new File(selectedProfilePicturePath);
                if (!selectedFile.isFile()) {
                    throw new TriggerProfileDataAccessException("Selected profile picture does not exist.");
                }

                BufferedImage image = ImageIO.read(selectedFile);

                if (image == null) {
                    throw new TriggerProfileDataAccessException("Selected file is not a valid image.");
                }

                String fileName = selectedFile.getName();
                int dotIndex = fileName.lastIndexOf('.');

                String extension = "";
                if (dotIndex >= 0) {extension = fileName.substring(dotIndex);
                }

                copiedPicture = new File(profilePicturesDirectory, UUID.randomUUID() + extension);

                Files.copy(selectedFile.toPath(), copiedPicture.toPath(), StandardCopyOption.REPLACE_EXISTING);
                picturePath = copiedPicture.getAbsolutePath();
            }

            String password = oldPassword;
            if (newPassword != null && !newPassword.isEmpty()) {
                password = newPassword;
            }

            // Update the user without replacing their account object.
            user.setName(newUsername);
            user.setPassword(password);
            user.setProfilePicturePath(picturePath);
            user.setAccountInfo(triggerProfile);

            // Move the account to its new username key if necessary.
            if (!oldUsername.equals(newUsername)) {
                accounts.remove(oldUsername);
            }

            accounts.put(newUsername, user);
            if (oldUsername.equals(currentUsername)) {
                this.currentUsername = newUsername;
            }

            save();
            saveTriggerPreferences();

        } catch (IOException | RuntimeException exception) {
            // Restore the original account information if saving fails.
            accounts.remove(newUsername);

            user.setName(oldUsername);
            user.setPassword(oldPassword);
            user.setProfilePicturePath(oldPicturePath);
            user.setAccountInfo(oldProfile);

            accounts.put(oldUsername, user);
            this.currentUsername = currentUsername;

            if (copiedPicture != null && copiedPicture.exists()) {
                copiedPicture.delete();
            }
            throw new TriggerProfileDataAccessException("Could not save account settings.");
        }
    }
}