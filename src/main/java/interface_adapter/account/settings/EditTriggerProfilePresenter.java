package interface_adapter.account.settings;

import interface_adapter.navigation.ViewSwitcher;
import java.util.Objects;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputData;

/** The Presenter for the EditTriggerProfile Use Case. */
public class EditTriggerProfilePresenter implements EditTriggerProfileOutputBoundary {
  private final EditTriggerProfileViewModel viewModel;
  private final ViewSwitcher viewSwitcher;
  private final Runnable refreshProfileOverview;

  /**
   * Connects settings results to the edit view, navigation port, and saved-profile refresh action.
   *
   * @param viewModel edit-profile presentation state observed by the settings view
   * @param viewSwitcher navigation port for displaying the edit-profile view
   * @param refreshProfileOverview action that reloads the overview after a confirmed settings save
   */
  public EditTriggerProfilePresenter(
      EditTriggerProfileViewModel viewModel,
      ViewSwitcher viewSwitcher,
      Runnable refreshProfileOverview) {
    this.viewModel = Objects.requireNonNull(viewModel);
    this.viewSwitcher = Objects.requireNonNull(viewSwitcher);
    this.refreshProfileOverview = Objects.requireNonNull(refreshProfileOverview);
  }

  @Override
  public void prepareSuccessView(EditTriggerProfileOutputData outputData) {
    EditTriggerProfileState state = viewModel.getState();

    state.setAvailableCategories(outputData.getAvailableTriggers());
    state.setTriggerProfile(outputData.getTriggerProfile());
    state.setUsername(outputData.getUsername());
    state.setErrorMessage(null);

    viewModel.notifyStateChanged();
    viewSwitcher.switchTo(EditTriggerProfileViewModel.VIEW_NAME);
  }

  @Override
  public void prepareSaveSuccessView() {
    // Reload the latest data from Supabase.
    refreshProfileOverview.run();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.getState().setErrorMessage(errorMessage);
    viewModel.notifyStateChanged();
  }
}
