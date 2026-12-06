package data_access.profile;

import java.time.Instant;
import java.util.Objects;

/**
 * One thing the signed-in user did in the community: added a warning or reviewed someone else's.
 *
 * <p>The note is already readable text, for example "Added a Violence warning at 0:52-1:10", so the
 * profile page does not need to know how Supabase stores the answers.
 */
public final class CommunityActivity {

  private final Instant when;
  private final String movieId;
  private final String note;

  /**
   * Creates one activity.
   *
   * @param when when it happened, or null if Supabase did not say
   * @param movieId the movie the warning belongs to
   * @param note what the user did, in words
   */
  public CommunityActivity(Instant when, String movieId, String note) {
    this.when = when;
    this.movieId = Objects.requireNonNull(movieId);
    this.note = Objects.requireNonNull(note);
  }

  /**
   * Gets when it happened.
   *
   * @return the time, or null if unknown
   */
  public Instant getWhen() {
    return when;
  }

  /**
   * Gets the movie the warning belongs to.
   *
   * @return the movie id
   */
  public String getMovieId() {
    return movieId;
  }

  /**
   * Gets what the user did.
   *
   * @return the readable note
   */
  public String getNote() {
    return note;
  }
}
