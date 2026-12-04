package use_case.create_category;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.TriggerCategory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class CreateCategoryInteractorTest {
    private final TriggerCategory existing = new TriggerCategory("violence", "Violence");
    private final InMemoryWarningDataAccessObject dao =
            new InMemoryWarningDataAccessObject(List.of(existing));
    private final Response response = new Response();
    private final CreateCategoryInteractor interactor = new CreateCategoryInteractor(dao, response);

    @Test
    void createdCategoryIsAvailableForWarningSubmission() {
        interactor.execute(new CreateCategoryInputData("  Flashing Lights ", "  Rapid changes in light. "));

        assertNull(response.error);
        assertEquals("Flashing Lights", response.selectedName);
        TriggerCategory saved = dao.findCategoryByName(response.selectedName).orElseThrow();
        assertEquals("Rapid changes in light.", saved.getDescription());
        assertTrue(saved.isCommunityCreated());
    }

    @Test
    void duplicateNameKeepsExistingCategory() {
        interactor.execute(new CreateCategoryInputData(" VIOLENCE ", "A replacement description."));

        assertNull(response.selectedName);
        assertEquals("A category with that name already exists.", response.error);
        assertSame(existing, dao.findCategoryByName("violence").orElseThrow());
        assertFalse(existing.isCommunityCreated());
    }

    @Test
    void rejectsMissingInput() {
        checkInvalid(null, "Please enter a category name.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingName(String name) {
        checkInvalid(new CreateCategoryInputData(name, "Heavy rainfall."),
                "Please enter a category name.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingDescription(String description) {
        checkInvalid(new CreateCategoryInputData("Storms", description),
                "Please enter a category description.");
    }

    @Test
    void reportsStorageFailure() {
        CreateCategoryInteractor failingInteractor = new CreateCategoryInteractor(category -> {
            throw new IllegalStateException("Storage unavailable");
        }, response);

        failingInteractor.execute(new CreateCategoryInputData("Storms", "Heavy rainfall."));

        assertNull(response.selectedName);
        assertEquals("Unable to save the category. Please try again.", response.error);
    }

    private void checkInvalid(CreateCategoryInputData input, String expectedMessage) {
        CreateCategoryInteractor validatingInteractor = new CreateCategoryInteractor(
                category -> fail("Invalid categories must not be saved."), response);

        validatingInteractor.execute(input);

        assertNull(response.selectedName);
        assertEquals(expectedMessage, response.error);
    }

    private static final class Response implements CreateCategoryOutputBoundary {
        private String selectedName;
        private String error;

        @Override
        public void prepareSuccessView(String categoryName) {
            selectedName = categoryName;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
