package use_case.analyze;

import entity.CaptionSegment;
import java.io.IOException;
import java.util.List;

/** Source of caption segments used by the subtitle-analysis application. */
public interface CaptionSource {

  /**
   * Reads caption segments from a subtitle file.
   *
   * @param path path of the caption file
   * @return caption segments in the source file
   * @throws IOException if the source file cannot be read
   */
  List<CaptionSegment> load(String path) throws IOException;
}
