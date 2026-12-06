package use_case.create_category;

/** Reports the result of attempting to create a Community category. */
public interface CreateCategoryOutputBoundary {
  /** Returns the saved name so the warning form can select the new category. */
  void prepareSuccessView(String categoryName);

  /** Presents a readable category validation or persistence failure. */
  void prepareFailView(String errorMessage);
}
