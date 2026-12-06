package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import detection.DefaultLexicon;
import entity.TriggerCategory;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TriggerCategoryCatalogTest {

  private static final Set<String> NAMES =
      TriggerCategoryCatalog.all().stream()
          .map(TriggerCategory::getName)
          .collect(Collectors.toSet());

  @Test
  void keepsTheFourOriginalPreferenceCategoriesSoSavedPreferencesStillLoad() {
    assertTrue(NAMES.containsAll(List.of("spiders", "blood", "heights", "clowns")));
  }

  @Test
  void everyCategorySubtitleAnalysisCanDetectCanBeChosen() {
    final Set<String> detectable =
        DefaultLexicon.forCategories(TriggerCategoryCatalog.all()).keySet().stream()
            .map(TriggerCategory::getName)
            .collect(Collectors.toSet());

    assertEquals(
        Set.of(
            "violence",
            "guns",
            "self_harm",
            "substance_use",
            "death",
            "spiders",
            "blood",
            "heights",
            "clowns"),
        detectable);
  }

  @Test
  void namesAreUniqueAndSorted() {
    final List<String> names =
        TriggerCategoryCatalog.all().stream()
            .map(TriggerCategory::getName)
            .collect(Collectors.toList());

    assertEquals(names.size(), new HashSet<>(names).size());
    assertEquals(names.stream().sorted().collect(Collectors.toList()), names);
  }

  @Test
  void matchesTheSupabaseTablePlusHeights() {
    assertEquals(129, TriggerCategoryCatalog.all().size());
  }
}
