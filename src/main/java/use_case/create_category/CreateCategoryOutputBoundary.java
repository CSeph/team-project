package use_case.create_category;

/** Presentation port for created categories and category-validation failures. */
public interface CreateCategoryOutputBoundary {
  /** Returns the saved name so the warning form can select the new category. */
  void prepareSuccessView(String categoryName);

  /**
   * Presents an invalid, duplicate, or unsuccessful category request.
   *
   * @param errorMessage failure explanation prepared by the use case
   */
  void prepareFailView(String errorMessage);
}
