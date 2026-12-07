package entity;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Canonical trigger categories shared by profiles, reports, and movie timelines. */
public final class TriggerCategoryCatalog {
  private static volatile List<TriggerCategory> categories =
      List.of(
          TriggerCategory.OTHER,
          new TriggerCategory("animal_harm", "Animal harm"),
          new TriggerCategory("blood", "Blood"),
          new TriggerCategory("clowns", "Clowns"),
          new TriggerCategory("death", "Death"),
          new TriggerCategory("flashing_lights", "Flashing lights"),
          new TriggerCategory("guns", "Guns / gunshots"),
          new TriggerCategory("heights", "Heights"),
          new TriggerCategory("loud_noises", "Loud noises"),
          new TriggerCategory("medical_procedures", "Medical procedures"),
          new TriggerCategory("self_harm", "Self-harm"),
          new TriggerCategory("sexual_violence", "Sexual violence"),
          new TriggerCategory("snakes", "Snakes"),
          new TriggerCategory("spiders", "Spiders"),
          new TriggerCategory("substance_use", "Substance use"),
          new TriggerCategory("violence", "Violence"));

  private TriggerCategoryCatalog() {}

  /** Returns the immutable canonical list, with Other first. */
  public static List<TriggerCategory> all() {
    return categories;
  }

  /** Replaces the fallback categories with the authoritative rows loaded from the database. */
  public static synchronized List<TriggerCategory> replaceFromDatabase(
      Collection<TriggerCategory> databaseCategories) {
    Objects.requireNonNull(databaseCategories, "databaseCategories must not be null");
    final Map<String, TriggerCategory> uniqueByName = new LinkedHashMap<>();
    for (TriggerCategory category : databaseCategories) {
      if (category != null) {
        uniqueByName.put(category.getName().toLowerCase(java.util.Locale.ROOT), category);
      }
    }
    categories =
        List.copyOf(
            uniqueByName.values().stream().sorted(displayOrder()).collect(Collectors.toList()));
    return categories;
  }

  /** Finds one category by its stable identifier, ignoring letter case. */
  public static Optional<TriggerCategory> find(String name) {
    if (name == null) {
      return Optional.empty();
    }
    return categories.stream()
        .filter(category -> category.getName().equalsIgnoreCase(name))
        .findFirst();
  }

  /** Sorts categories alphabetically while keeping Other at the top. */
  public static Comparator<TriggerCategory> displayOrder() {
    return Comparator.comparing((TriggerCategory category) -> !"other".equals(category.getName()))
        .thenComparing(TriggerCategory::getDisplayName, String.CASE_INSENSITIVE_ORDER);
  }
}
