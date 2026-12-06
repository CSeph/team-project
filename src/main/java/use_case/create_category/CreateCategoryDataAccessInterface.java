package use_case.create_category;

import entity.TriggerCategory;

/** Persistence port for creating a uniquely named community trigger category. */
public interface CreateCategoryDataAccessInterface {
  /**
   * Saves a new category, or returns false if its name is already in use. Category names are
   * compared without regard to case or surrounding spaces.
   */
  boolean addCategoryIfAbsent(TriggerCategory category);
}
