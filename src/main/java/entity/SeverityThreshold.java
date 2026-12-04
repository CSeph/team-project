package entity;

/** Represents how sensitive the User is to the selected Trigger. */
public enum SeverityThreshold {
    /**
     * Indicates that only prominent content related to a trigger should be warned.
     */
    LOW,
    /**
     * Indicates that prominent and noticeable references to the trigger should be warned.
     */
    MEDIUM,
    /**
     * Indicates that all content related to that trigger is declared.
     */
    HIGH
}
