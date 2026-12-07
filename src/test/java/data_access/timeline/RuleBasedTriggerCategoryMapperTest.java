package data_access.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.TriggerCategory;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link RuleBasedTriggerCategoryMapper}. */
class RuleBasedTriggerCategoryMapperTest {
  private static final TriggerCategory BLOOD = new TriggerCategory("blood", "Blood");
  private static final TriggerCategory VIOLENCE = new TriggerCategory("violence", "Violence");
  private static final TriggerCategory SPIDERS = new TriggerCategory("spiders", "Spiders");

  private final RuleBasedTriggerCategoryMapper mapper =
      new RuleBasedTriggerCategoryMapper(List.of(BLOOD, VIOLENCE, SPIDERS, TriggerCategory.OTHER));

  @Test
  void mapsExactDisplayNamesAndProviderKeywordsToCanonicalCategories() {
    assertEquals(BLOOD, mapper.mapCategory("ddd:12", "Gore or Blood"));
    assertEquals(SPIDERS, mapper.mapCategory("ddd:45", "Are there spiders?"));
    assertEquals(VIOLENCE, mapper.mapCategory("ddd:88", "Physical Assault"));
  }

  @Test
  void fallsBackToOtherWhenTopicCannotBeMatched() {
    assertEquals(TriggerCategory.OTHER, mapper.mapCategory("ddd:999", "Unusual Plot Twist"));
    assertEquals(TriggerCategory.OTHER, mapper.mapCategory(null, null));
  }
}
