package entity;

import java.util.Objects;

public final class TriggerCategory {
    public static final TriggerCategory OTHER = new TriggerCategory("other", "Other");

    private final String name;
    private final String displayName;
    private final String description;

    public TriggerCategory(String name, String displayName) {
        this(name, displayName, null);
    }

    public TriggerCategory(String name, String displayName, String description) {
        if (name == null || name.isBlank() || displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("A trigger category needs a name and display name.");
        }
        this.name = name.strip();
        this.displayName = displayName.strip();
        this.description = description == null ? null : description.strip();
    }

    public static TriggerCategory community(String name, String description) {
        if (name == null || name.isBlank() || description == null || description.isBlank()) {
            throw new IllegalArgumentException("A custom category requires a name and description.");
        }
        return new TriggerCategory(name.strip(), name.strip(), description.strip());
    }

    public boolean isCommunityCreated() {
        return description != null;
    }

    public String getDescription() {
        return description;
    }


    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (!(o instanceof TriggerCategory)) {
            return false;

        }
        TriggerCategory other = (TriggerCategory) o;
        return Objects.equals(name, other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return displayName;
    }

}
