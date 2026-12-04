package entity.location;

import java.util.Objects;

/**
 * Represents an untimed or whole-media trigger warning without start or end bounds.
 */
public final class UnspecifiedLocation implements TriggerLocation {
  private static final String DEFAULT_LABEL = "Throughout media (no timestamp)";
  private final String label;

  /**
   * Creates an unspecified location with the default display label.
   */
  public UnspecifiedLocation() {
    this(DEFAULT_LABEL);
  }

  /**
   * Creates an unspecified location with a custom display label.
   *
   * @param label display text when no specific span exists
   */
  public UnspecifiedLocation(String label) {
    this.label = (label == null || label.isBlank()) ? DEFAULT_LABEL : label.trim();
  }

  /**
   * Returns the descriptive label for this unspecified location.
   *
   * @return location label
   */
  public String getLabel() {
    return label;
  }

  @Override
  public boolean isSpecified() {
    return false;
  }

  @Override
  public int compareTo(TriggerLocation other) {
    Objects.requireNonNull(other, "other must not be null");
    if (other.isSpecified()) {
      return 1; // untimed sorts after any specific location
    }
    if (other instanceof UnspecifiedLocation) {
      return label.compareTo(((UnspecifiedLocation) other).label);
    }
    return 0;
  }

  @Override
  public String formatLocation() {
    return label;
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof UnspecifiedLocation)) {
      return false;
    }
    final UnspecifiedLocation other = (UnspecifiedLocation) obj;
    return Objects.equals(label, other.label);
  }

  @Override
  public int hashCode() {
    return Objects.hash(label);
  }
}
