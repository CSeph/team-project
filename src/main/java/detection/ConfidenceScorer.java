package detection;

import java.util.List;

/**
 * Decides how confident a keyword detection is. Different strategies (rules, a trained model, ...)
 * can be swapped in without changing the detector.
 */
public interface ConfidenceScorer {

  /**
   * Estimates trigger confidence from matched lexicon terms and caption context.
   *
   * @param matchedTerms the lexicon terms found in the caption, in lexicon order (at least one)
   * @param captionText the caption, lowercased
   * @return a confidence between 0 and 1
   */
  double score(List<String> matchedTerms, String captionText);
}
