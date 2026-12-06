package use_case.create_category;

/** Entry point for the optional Community category creation use case. */
public interface CreateCategoryInputBoundary {
  /** Submits the proposed category fields for validation and storage. */
  void execute(CreateCategoryInputData input);
}
