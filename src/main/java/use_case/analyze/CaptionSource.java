package use_case.analyze;

import entity.CaptionSegment;
import java.io.IOException;
import java.util.List;

/** Caption-loading port that converts a selected file into timestamped segments. */
public interface CaptionSource {

  /**
   * Loads the file chosen in the Analyze view as timestamped caption segments.
   *
   * @param path selected subtitle-file path
   * @return parsed caption segments
   * @throws IOException if the subtitle file cannot be read
   */
  List<CaptionSegment> load(String path) throws IOException;
}
