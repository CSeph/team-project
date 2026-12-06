package interface_adapter.analyze;

/** What the playback preview should show at one moment. */
public final class PlaybackFrame {

  /** No jump needed. */
  public static final long NO_SKIP = -1;

  private final String captionText;
  private final String banner;
  private final long skipToMillis;

  /** Captures the caption, notice and optional jump target for one playback moment. */
  public PlaybackFrame(String captionText, String banner, long skipToMillis) {
    this.captionText = captionText;
    this.banner = banner;
    this.skipToMillis = skipToMillis;
  }

  public String getCaptionText() {
    return captionText;
  }

  /** A notice above the caption, such as an upcoming-trigger warning; empty if none. */
  public String getBanner() {
    return banner;
  }

  /** Where playback should jump to, or {@link #NO_SKIP}. */
  public long getSkipToMillis() {
    return skipToMillis;
  }
}
