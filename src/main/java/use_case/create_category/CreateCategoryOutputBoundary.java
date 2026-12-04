package use_case.create_category;

public interface CreateCategoryOutputBoundary {
    /** Returns the saved name so the warning form can select the new category. */
    void prepareSuccessView(String categoryName);

    void prepareFailView(String errorMessage);
}
