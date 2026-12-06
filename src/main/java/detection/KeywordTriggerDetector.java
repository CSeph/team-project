package detection;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import use_case.analyze.TriggerDetector;

/** Finds lexicon matches in subtitle captions and assigns a confidence score. */
public class KeywordTriggerDetector implements TriggerDetector {

  private final Map<TriggerCategory, List<String>> lexicon;
  private final ConfidenceScorer scorer;

  /** Selects the trigger lexicon and confidence-scoring strategy. */
  public KeywordTriggerDetector(
      Map<TriggerCategory, List<String>> lexicon, ConfidenceScorer scorer) {
    this.lexicon = lexicon;
    this.scorer = scorer;
  }

  /** Selects the trigger lexicon with the default heuristic confidence strategy. */
  public KeywordTriggerDetector(Map<TriggerCategory, List<String>> lexicon) {
    this(lexicon, new HeuristicConfidenceScorer());
  }

  @Override
  public List<TriggerDetection> detect(List<CaptionSegment> segments) {

    List<TriggerDetection> detections = new ArrayList<>();

    for (CaptionSegment segment : segments) {
      String text = segment.getText().toLowerCase(Locale.ROOT);
      for (Map.Entry<TriggerCategory, List<String>> entry : lexicon.entrySet()) {
        TriggerCategory category = entry.getKey();
        List<String> words = entry.getValue();

        List<String> matches = new ArrayList<>();
        for (String word : words) {
          String lowerWord = word.toLowerCase(Locale.ROOT);
          if (containsWholeWord(text, lowerWord)) {
            matches.add(lowerWord);
          }
        }

        if (!matches.isEmpty()) {
          double confidence = scorer.score(matches, text);
          detections.add(new TriggerDetection(category, segment, matches.get(0), confidence));
        }
      }
    }
    return detections;
  }

  private boolean containsWholeWord(String text, String word) {
    String regex = "\\b" + Pattern.quote(word) + "\\b";

    return Pattern.compile(regex).matcher(text).find();
  }
}
