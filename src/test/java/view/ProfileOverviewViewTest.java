package view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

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
}