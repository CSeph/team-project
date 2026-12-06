package detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.TriggerCategory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DefaultLexiconTest {

  @Test
  void usesTheGivenCategoryObjects() {
    TriggerCategory spiders = new TriggerCategory("spiders", "Spiders");

    Map<TriggerCategory, List<String>> lexicon = DefaultLexicon.forCategories(List.of(spiders));

    assertEquals(1, lexicon.size());
    assertTrue(lexicon.get(spiders).contains("tarantula"));
  }

  @Test
  void leavesOutCategoriesWithoutKeywords() {
    TriggerCategory other = new TriggerCategory("other", "Other");
    TriggerCategory blood = new TriggerCategory("blood", "Blood");

    Map<TriggerCategory, List<String>> lexicon =
        DefaultLexicon.forCategories(List.of(other, blood));

    assertEquals(1, lexicon.size());
    assertTrue(lexicon.containsKey(blood));
  }
}
