package use_case.submit_warning;

/** Output data returned after a trigger warning has been submitted successfully. */
public final class SubmitWarningOutputData {

  private final String warningId;
  private final String confirmation;

  /**
   * Captures a confirmed warning identity and its presentation message.
   *
   * @param warningId identity of the warning whose save succeeded
   * @param confirmation confirmation text to display to the submitter
   */
  public SubmitWarningOutputData(String warningId, String confirmation) {
    this.warningId = warningId;
    this.confirmation = confirmation;
  }

  public String getWarningId() {
    return warningId;
  }

  public String getConfirmation() {
    return confirmation;
  }
}
