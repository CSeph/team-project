package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.List;

/** Stores analysis rows, playback choices, save status and the associated movie identity. */
public class AnalyzeState {

  private List<DetectionRow> rows = new ArrayList<>();
  private String message = "Choose a subtitle (.srt) file to analyze.";
  private String error = "";
  private PlaybackTimeline timeline = PlaybackTimeline.empty();
  private String saveMessage = "";
  private boolean saveError;
  private String analyzedMediaId;

  public List<DetectionRow> getRows() {
    return rows;
  }

  public void setRows(List<DetectionRow> rows) {
    this.rows = rows;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }

  public PlaybackTimeline getTimeline() {
    return timeline;
  }

  public void setTimeline(PlaybackTimeline timeline) {
    this.timeline = timeline;
  }

  /** Result of saving accepted triggers; empty if nothing was saved yet. */
  public String getSaveMessage() {
    return saveMessage;
  }

  public void setSaveMessage(String saveMessage) {
    this.saveMessage = saveMessage;
  }

  public boolean isSaveError() {
    return saveError;
  }

  public void setSaveError(boolean saveError) {
    this.saveError = saveError;
  }

  /**
   * Returns the movie identity associated with the currently displayed analysis.
   *
   * @return the movie the shown results belong to, or null if none
   */
  public String getAnalyzedMediaId() {
    return analyzedMediaId;
  }

  public void setAnalyzedMediaId(String analyzedMediaId) {
    this.analyzedMediaId = analyzedMediaId;
  }
}
