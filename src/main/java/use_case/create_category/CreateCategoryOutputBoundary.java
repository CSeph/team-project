package use_case.create_category;

/** Reports the result of attempting to create a Community category. */
public interface CreateCategoryOutputBoundary {
    /** Returns the saved name so the warning form can select the new category. */
    void prepareSuccessView(String categoryName);

    void prepareFailView(String errorMessage);
}
