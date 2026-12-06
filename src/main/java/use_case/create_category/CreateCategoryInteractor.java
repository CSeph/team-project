package use_case.create_category;

import entity.TriggerCategory;

/** Validates community categories and presents the result of storing a new category. */
public final class CreateCategoryInteractor implements CreateCategoryInputBoundary {
  private final CreateCategoryDataAccessInterface dataAccess;
  private final CreateCategoryOutputBoundary output;

  /**
   * Connects category validation to persistence and presentation ports.
   *
   * @param dataAccess store that inserts the category only when its name is available
   * @param output presenter that receives the stored name or a failure
   */
  public CreateCategoryInteractor(
      CreateCategoryDataAccessInterface dataAccess, CreateCategoryOutputBoundary output) {
    this.dataAccess = dataAccess;
    this.output = output;
  }

  @Override
  public void execute(CreateCategoryInputData input) {
    if (input == null || input.getName() == null || input.getName().isBlank()) {
      output.prepareFailView("Please enter a category name.");
      return;
    }
    if (input.getDescription() == null || input.getDescription().isBlank()) {
      output.prepareFailView("Please enter a category description.");
      return;
    }

    TriggerCategory category = TriggerCategory.community(input.getName(), input.getDescription());
    final boolean created;
    try {
      created = dataAccess.addCategoryIfAbsent(category);
    } catch (RuntimeException exception) {
      output.prepareFailView("Unable to save the category. Please try again.");
      return;
    }
    if (created) {
      output.prepareSuccessView(category.getName());
    } else {
      output.prepareFailView("A category with that name already exists.");
    }
  }
}
