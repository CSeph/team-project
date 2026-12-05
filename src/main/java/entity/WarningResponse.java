package entity;

/** Represents how the application should respond to the selected Trigger */
public enum WarningResponse {
    /**
     * Displays a warning to inform user about an altered triggering content.
     */
    SHOW_WARNING,
    /**
     * Allows user to skip flagged content.
     */
    SKIP_CONTENT,
    /**
     * Allows user to mute the audio during flagged scenes.
     */
    MUTE_CONTENT
}
