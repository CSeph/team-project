package use_case.create_category;

/** Entry point for the optional Community category creation use case. */
public interface CreateCategoryInputBoundary {
    void execute(CreateCategoryInputData input);
}
