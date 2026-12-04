package entity.media;

import java.util.List;

/**
 * Represents a piece of media whose trigger warnings can be viewed on a timeline.
 *
 * <p>SOLID: DIP and OCP let timeline features depend on {@code Media} so future media types (for
 * example, books) can be added without modifying timeline logic.
 */
public interface Media {
  /**
   * Returns the unique media identifier.
   *
   * @return unique media ID
   */
  String getId();

  /**
   * Returns the display title of the media item.
   *
   * @return media title
   */
  String getTitle();

  /**
   * Returns the media summary or overview text, or {@code null} when absent.
   *
   * @return media overview text
   */
  String getOverview();

  /**
   * Returns the genre labels associated with this media item.
   *
   * @return immutable list of genres
   */
  List<String> getGenres();
}
