package data_access.timeline;

import entity.TriggerCategory;
import java.util.List;
import java.util.Objects;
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
    // TODO(mapper-1): Normalize topicId and topicName (lowercase/trim).
    //
    // TODO(mapper-2): Match against exact/synonym aliases in availableCategories (or load an
    //   external keyword mapping rule set). Return the matching TriggerCategory if found.
    //
    // TODO(mapper-3): Fall back to any "other" category in availableCategories or OTHER_CATEGORY.
    Objects.requireNonNull(availableCategories);
    throw new UnsupportedOperationException(
        "TODO: implement RuleBasedTriggerCategoryMapper.mapCategory");
  }
}
