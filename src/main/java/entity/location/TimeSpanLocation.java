package entity.location;

import java.util.Objects;

/**
 * Represents a timestamp interval inside a time-based media item such as a movie.
 */
public final class TimeSpanLocation implements TriggerLocation {
  private final long startMillis;
  private final long endMillis;

  /**
   * Creates a validated timestamp span.
   *
   * @param startMillis start time in milliseconds (must be non-negative)
   * @param endMillis end time in milliseconds (must be greater than or equal to start)
   */
  public TimeSpanLocation(long startMillis, long endMillis) {
    if (startMillis < 0 || endMillis < startMillis) {
      throw new IllegalArgumentException(
          "TimeSpanLocation requires 0 <= startMillis <= endMillis.");
    }
    this.startMillis = startMillis;
    this.endMillis = endMillis;
  }

  /**
   * Returns the trigger start timestamp in milliseconds.
   *
   * @return start time in milliseconds
   */
  public long getStartMillis() {
    return startMillis;
  }

  /**
   * Returns the trigger end timestamp in milliseconds.
   *
   * @return end time in milliseconds
   */
  public long getEndMillis() {
    return endMillis;
  }

  @Override
  public boolean isSpecified() {
    return true;
  }

  @Override
  public int compareTo(TriggerLocation other) {
    Objects.requireNonNull(other, "other must not be null");
    if (!other.isSpecified()) {
      return -1; // timed locations always sort before untimed ones
    }
    if (!(other instanceof TimeSpanLocation)) {
      throw new IllegalArgumentException(
              "Cannot compare TimeSpanLocation with " + other.getClass().getSimpleName());
    }
    final TimeSpanLocation that = (TimeSpanLocation) other;
    final int byStart = Long.compare(startMillis, that.startMillis);
    return byStart != 0 ? byStart : Long.compare(endMillis, that.endMillis);
  }

  @Override
  public String formatLocation() {
    return formatTimestamp(startMillis) + " - " + formatTimestamp(endMillis);
  }

  private static String formatTimestamp(long millis) {
    final long totalSeconds = millis / 1000L;
    final long hours = totalSeconds / 3600L;
    final long minutes = (totalSeconds % 3600L) / 60L;
    final long seconds = totalSeconds % 60L;
    if (hours > 0) {
      return String.format("%d:%02d:%02d", hours, minutes, seconds);
    }
    return String.format("%02d:%02d", minutes, seconds);
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof TimeSpanLocation)) {
      return false;
    }
    final TimeSpanLocation other = (TimeSpanLocation) obj;
    return startMillis == other.startMillis && endMillis == other.endMillis;
  }

  @Override
  public int hashCode() {
    return Objects.hash(startMillis, endMillis);
  }
}
