package detection;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Rule-based confidence. A heuristic, not a calibrated probability: specific phrases score high,
 * words with common harmless meanings score low, several matches raise the score, and a negation
 * just before the term halves it.
 */
public class HeuristicConfidenceScorer implements ConfidenceScorer {

  static final double PHRASE = 0.85;
  static final double CLEAR_WORD = 0.65;
  static final double AMBIGUOUS_WORD = 0.35;
  static final double EXTRA_MATCH_BONUS = 0.1;
  static final double MAX = 0.95;

  /** Words that often appear in harmless contexts ("a good shot", "fall asleep"). */
  private static final Set<String> AMBIGUOUS =
      Set.of(
          "shot",
          "shots",
          "shoot",
          "shooting",
          "fall",
          "falling",
          "edge",
          "jump",
          "web",
          "needle",
          "pills",
          "killed",
          "kill");

  private static final String NEGATIONS = "(no|not|never|without|n't)";

  @Override
  public double score(List<String> matchedTerms, String captionText) {
    double best = 0;
    for (String term : matchedTerms) {
      best = Math.max(best, baseScore(term));
    }

    double score = Math.min(MAX, best + EXTRA_MATCH_BONUS * (matchedTerms.size() - 1));

    if (isNegated(matchedTerms.get(0), captionText)) {
      score = score / 2;
    }
    return score;
  }

  private double baseScore(String term) {
    if (term.contains(" ")) {
      return PHRASE;
    }
    if (AMBIGUOUS.contains(term)) {
      return AMBIGUOUS_WORD;
    }
    return CLEAR_WORD;
  }

  /** True if a negation word appears within the two words before the term. */
  private boolean isNegated(String term, String captionText) {
    String regex =
        "\\b"
            + NEGATIONS
            + "\\b\\W+(\\w+\\W+)?"
            + Pattern.quote(term)
            + "\\b"
            + "|"
            + "n't\\W+(\\w+\\W+)?"
            + Pattern.quote(term)
            + "\\b";
    return Pattern.compile(regex).matcher(captionText).find();
  }
}
