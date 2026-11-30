package use_case.create_category;

/** The name and description entered on the community category form. */
public final class CreateCategoryInputData {
    private final String name;
    private final String description;

    public CreateCategoryInputData(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
