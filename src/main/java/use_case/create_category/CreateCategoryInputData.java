package use_case.create_category;

/** The name and description entered on the community category form. */
public final class CreateCategoryInputData {
  private final String name;
  private final String description;

  /**
   * Captures the fields entered on the community category form.
   *
   * @param name proposed category name
   * @param description description of the triggering content
   */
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
