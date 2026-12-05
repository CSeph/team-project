package data_access.timeline;

import entity.TriggerCategory;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import use_case.timeline.TriggerCategoryMapper;

/**
 * Rule-based mapper aligning external provider trigger topics to saved {@link TriggerCategory}
 * definitions with an {@code Other} fallback.
 */
public class RuleBasedTriggerCategoryMapper implements TriggerCategoryMapper {
  public static final TriggerCategory OTHER_CATEGORY = new TriggerCategory("other", "Other");

  private final List<TriggerCategory> availableCategories;

  /**
   * Creates a mapper using the application's known trigger categories.
   *
   * @param availableCategories known trigger categories
   */
  public RuleBasedTriggerCategoryMapper(List<TriggerCategory> availableCategories) {
    this.availableCategories =
        availableCategories == null ? List.of() : List.copyOf(availableCategories);
  }

  @Override
  public TriggerCategory mapCategory(String topicId, String topicName) {
    final String normalizedId = normalize(topicId);
    final String normalizedName = normalize(topicName);
    for (TriggerCategory category : availableCategories) {
      final String name = normalize(category.getName());
      final String displayName = normalize(category.getDisplayName());
      if ((!normalizedId.isEmpty() && normalizedId.equals(name))
          || (!normalizedName.isEmpty()
              && (normalizedName.equals(name) || normalizedName.equals(displayName)))) {
        return category;
      }

      for (String alias : aliasesFor(category)) {
        final String normalizedAlias = normalize(alias);
        if (containsPhrase(normalizedName, normalizedAlias)
            || containsPhrase(normalizedId, normalizedAlias)) {
          return category;
        }
      }
    }
    return availableCategories.stream()
        .filter(category -> "other".equals(normalize(category.getName())))
        .findFirst()
        .orElse(OTHER_CATEGORY);
  }

  private static String normalize(String value) {
    return value == null
        ? ""
        : value.strip().toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
  }

  private static boolean containsPhrase(String text, String phrase) {
    return !text.isEmpty() && !phrase.isEmpty() && (" " + text + " ").contains(" " + phrase + " ");
  }

  private static Set<String> aliasesFor(TriggerCategory category) {
    final String name = normalize(category.getName());
    final String label = normalize(category.getDisplayName());
    if (name.contains("blood") || label.contains("blood")) {
      return Set.of("blood", "gore", "bleeding", "gory");
    }
    if (name.contains("violence") || label.contains("violence")) {
      return Set.of("violence", "physical assault", "assault", "fight", "fighting");
    }
    if (name.contains("spider") || label.contains("spider")) {
      return Set.of("spider", "spiders", "arachnid", "arachnids");
    }
    return name.equals(label) ? Set.of(name) : Set.of(name, label);
  }
}
