package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import interface_adapter.profile_overview.ProfileOverviewViewModel;

class ProfileOverviewViewTest {

    @Test
    void preferenceSummarySplitsIntoNameThresholdAndAction() {
        assertArrayEquals(new String[] {"Violence", "Medium threshold", "Show warning"},
                ProfileOverviewView.splitPreference("Violence: Medium threshold, show warning"));
    }

    @Test
    void preferenceWithoutActionKeepsTheThreshold() {
        assertArrayEquals(new String[] {"Heights", "Low threshold", ""},
                ProfileOverviewView.splitPreference("Heights: Low threshold"));
    }

    @Test
    void unexpectedPreferenceTextIsKeptWhole() {
        assertArrayEquals(new String[] {"Injected preference", "", ""},
                ProfileOverviewView.splitPreference("Injected preference"));
    }

    @Test
    void reviewSplitsIntoMovieAndText() {
        assertArrayEquals(new String[] {"Scream (1996)", "The warning was accurate"},
                ProfileOverviewView.splitReview("Scream (1996): the warning was accurate"));
        assertArrayEquals(new String[] {"", "Great app"},
                ProfileOverviewView.splitReview("Great app"));
    }

    @Test
    void initialsUseUpToTwoWords() {
        assertEquals("S", ProfileOverviewView.initials("seph"));
        assertEquals("AM", ProfileOverviewView.initials("alex morgan"));
        assertEquals("NU", ProfileOverviewView.initials("new_user"));
        assertEquals("?", ProfileOverviewView.initials(" "));
    }

    @Test
    void avatarShowsThePictureAndGoesBackToInitialsWithoutOne() throws IOException {
        final Path picture = Files.createTempFile("avatar", ".png");
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", picture.toFile());
        final ProfileOverviewViewModel viewModel = new ProfileOverviewViewModel();
        final ProfileOverviewView view = new ProfileOverviewView(viewModel);
        final UiTheme.Avatar avatar = find(view, UiTheme.Avatar.class);

        viewModel.getState().setUsername("seph");
        viewModel.getState().setProfilePicturePath(picture.toString());
        viewModel.notifyStateChanged();
        assertTrue(avatar.hasImage());

        viewModel.getState().setProfilePicturePath(null);
        viewModel.notifyStateChanged();
        assertFalse(avatar.hasImage());
        assertEquals("S", avatar.getText());
    }

    private static <T> T find(Container root, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                final T found = find((Container) child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
