package use_case.create_category;

/** Input port for creating a community trigger category. */
public interface CreateCategoryInputBoundary {
  /**
   * Validates and creates the category requested by the community form.
   *
   * @param input entered category name and description
   */
  void execute(CreateCategoryInputData input);
}
