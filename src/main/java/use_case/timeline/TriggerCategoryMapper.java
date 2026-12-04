package use_case.timeline;

import entity.TriggerCategory;

/**
 * Maps external provider trigger topics onto the application's {@link TriggerCategory} vocabulary.
 *
 * <p>SOLID: DIP and OCP keep DAOs and interactors decoupled from matching rules so an AI or
 * lexicon-based mapper can be plugged in later without changing callers.
 */
public interface TriggerCategoryMapper {
  /**
   * Resolves a provider trigger topic identifier and display label to a {@link TriggerCategory}.
   *
   * @param topicId stable provider trigger identifier
   * @param topicName human-readable trigger topic name
   * @return mapped {@link TriggerCategory}, falling back to {@code OTHER} when unmatched
   */
  TriggerCategory mapCategory(String topicId, String topicName);
}
