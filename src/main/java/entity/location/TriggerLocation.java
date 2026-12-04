package entity.location;

/**
 * Represents where a trigger occurs within a piece of media.
 *
 * <p>Implementations cover timed video spans ({@link TimeSpanLocation}), book page ranges
 * ({@link PageSpanLocation}), and untimed or whole-media warnings ({@link UnspecifiedLocation}).
 */
public interface TriggerLocation {
  /**
   * Indicates whether this location identifies a concrete span inside the media.
   *
   * @return {@code true} for specific time or page spans; {@code false} for unspecified locations
   */
  boolean isSpecified();

  /**
   * Formats the location for user-facing display.
   *
   * @return formatted location text
   */
  String formatLocation();
}
