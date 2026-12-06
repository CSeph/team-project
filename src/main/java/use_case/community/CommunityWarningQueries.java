package use_case.community;

import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import java.util.List;

/** Read-only lists used by the community warning and review forms. */
public interface CommunityWarningQueries {
  /**
   * Loads the categories available to the community warning form.
   *
   * @return available trigger categories
   */
  List<TriggerCategory> listCategories();

  /**
   * Loads warnings associated with the selected media identity.
   *
   * @param mediaId identity of the selected movie
   * @return warnings available for that movie
   */
  List<TriggerWarning> findWarningsByMediaId(String mediaId);

  /**
   * Loads comments associated with one selected community warning.
   *
   * @param warningId identity of the warning being viewed
   * @return comments available for that warning
   */
  List<WarningComment> findCommentsByWarningId(String warningId);
}
