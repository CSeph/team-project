package detection;

import entity.TriggerCategory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Supplies the built-in keyword catalogue for supported trigger categories. */
public final class DefaultLexicon {

  private static final Map<String, List<String>> KEYWORDS_BY_NAME =
      Map.of(
          "violence",
              List.of(
                  "kill",
                  "kills",
                  "killed",
                  "killing",
                  "stab",
                  "stabbed",
                  "stabbing",
                  "murder",
                  "murdered"),
          "guns",
              List.of(
                  "gun",
                  "guns",
                  "gunshot",
                  "gunshots",
                  "shoot",
                  "shot",
                  "shots",
                  "shooting",
                  "bullet",
                  "bullets"),
          "self_harm",
              List.of(
                  "suicide",
                  "kill myself",
                  "hurt myself",
                  "cut myself",
                  "self-harm",
                  "overdose",
                  "overdosed"),
          "substance_use", List.of("drunk", "cocaine", "heroin", "pills", "drugs", "needle"),
          "death", List.of("dead", "died", "dying", "death", "funeral", "corpse"),
          "spiders", List.of("spider", "spiders", "tarantula", "cobweb", "web"),
          "blood", List.of("blood", "bleeding", "bloody", "bled"),
          "heights",
              List.of("cliff", "ledge", "rooftop", "edge", "fall", "falling", "look down", "jump"),
          "clowns", List.of("clown", "clowns", "circus"));

  private DefaultLexicon() {}

  /**
   * Selects the built-in keyword lists for the supplied supported categories.
   *
   * @param categories categories requested by analysis composition
   * @return matching categories and their keyword lists
   */
  public static Map<TriggerCategory, List<String>> forCategories(List<TriggerCategory> categories) {
    Map<TriggerCategory, List<String>> lexicon = new LinkedHashMap<>();
    for (TriggerCategory category : categories) {
      List<String> keywords = KEYWORDS_BY_NAME.get(category.getName());
      if (keywords != null) {
        lexicon.put(category, keywords);
      }
    }
    return lexicon;
  }
}
