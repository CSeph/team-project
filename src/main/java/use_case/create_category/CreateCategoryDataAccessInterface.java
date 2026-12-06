package use_case.create_category;

import entity.TriggerCategory;

/** Storage contract for adding a category if its name is available. */
public interface CreateCategoryDataAccessInterface {
    /**
     * Saves a new category, or returns false if its name is already in use.
     * Category names are compared without regard to case or surrounding spaces.
     */
    boolean addCategoryIfAbsent(TriggerCategory category);
}
