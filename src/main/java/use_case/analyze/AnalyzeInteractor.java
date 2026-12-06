package use_case.analyze;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Loads captions, applies trigger detection, and presents selected detections in time order. */
public class AnalyzeInteractor implements AnalyzeInputBoundary {

  private final CaptionSource captionSource;
  private final TriggerDetector detector;
  private final AnalyzeOutputBoundary presenter;
  private final SelectedTriggersDataAccessInterface selectedTriggers;

  /**
   * Connects subtitle loading and detection to account preferences and presentation.
   *
   * @param captionSource port that loads the selected subtitle file
   * @param detector strategy that identifies potential trigger content
   * @param presenter receiver of analysis rows or file failures
   * @param selectedTriggers source of account selections and warning responses
   */
  public AnalyzeInteractor(
      CaptionSource captionSource,
      TriggerDetector detector,
      AnalyzeOutputBoundary presenter,
      SelectedTriggersDataAccessInterface selectedTriggers) {
    this.captionSource = captionSource;
    this.detector = detector;
    this.presenter = presenter;
    this.selectedTriggers = selectedTriggers;
  }

  /**
   * Creates analysis without an additional account-preference source.
   *
   * @param captionSource port that loads the selected subtitle file
   * @param detector strategy that identifies potential trigger content
   * @param presenter receiver of analysis rows or file failures
   */
  public AnalyzeInteractor(
      CaptionSource captionSource, TriggerDetector detector, AnalyzeOutputBoundary presenter) {
    this(captionSource, detector, presenter, List::of);
  }

  @Override
  public void execute(AnalyzeInputData inputData) {
    List<CaptionSegment> segments;
    try {
      segments = captionSource.load(inputData.getFilePath());
    } catch (IOException e) {
      presenter.prepareFailView("Could not open the file: " + inputData.getFilePath());
      return;
    } catch (InvalidCaptionFileException e) {
      presenter.prepareFailView("Invalid subtitle file: " + e.getMessage());
      return;
    }

    if (segments.isEmpty()) {
      presenter.prepareFailView("No captions found. Is this an SRT file?");
      return;
    }

    List<TriggerCategory> selected = inputData.getSelectedCategories();
    if (selected.isEmpty()) {
      selected = selectedTriggers.getSelectedTriggers();
    }

    List<TriggerDetection> detections = new ArrayList<>();
    for (TriggerDetection detection : detector.detect(segments)) {
      if (selected.isEmpty() || selected.contains(detection.getCategory())) {
        detections.add(detection);
      }
    }
    detections.sort(Comparator.comparingLong(d -> d.getSegment().getStartMillis()));

    presenter.prepareSuccessView(
        new AnalyzeOutputData(detections, selectedTriggers.getWarningResponses()));
  }
}
