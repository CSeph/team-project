package detection;

import entity.TriggerCategory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Supplies the built-in keyword catalogue for supported trigger categories. */
public final class DefaultLexicon {

  private static final Map<String, List<String>> KEYWORDS_BY_NAME =
      Map.ofEntries(
          Map.entry(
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
                  "murdered")),
          Map.entry(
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
                  "bullets")),
          Map.entry(
              "self_harm",
              List.of(
                  "suicide",
                  "kill myself",
                  "hurt myself",
                  "cut myself",
                  "self-harm",
                  "overdose",
                  "overdosed")),
          Map.entry(
              "substance_use", List.of("drunk", "cocaine", "heroin", "pills", "drugs", "needle")),
          Map.entry("death", List.of("dead", "died", "dying", "death", "funeral", "corpse")),
          Map.entry("spiders", List.of("spider", "spiders", "tarantula", "cobweb", "web")),
          Map.entry("snakes", List.of("snake", "snakes", "cobra", "rattlesnake", "python")),
          Map.entry("blood", List.of("blood", "bleeding", "bloody", "bled")),
          Map.entry(
              "heights",
              List.of("cliff", "ledge", "rooftop", "edge", "fall", "falling", "look down", "jump")),
          Map.entry(
              "animal_harm",
              List.of("animal", "dog", "puppy", "cat", "horse", "pet", "wounded", "injured")),
          Map.entry(
              "sexual_violence",
              List.of("sexual assault", "rape", "molest", "nonconsensual")),
          Map.entry(
              "flashing_lights",
              List.of("flashing lights", "strobe", "strobing", "rapid flashes")),
          Map.entry(
              "loud_noises", List.of("loud noise", "screaming", "explosion", "sudden bang")),
          Map.entry(
              "medical_procedures",
              List.of("surgery", "injection", "needle", "medical procedure")),
          Map.entry("clowns", List.of("clown", "clowns", "circus")));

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
