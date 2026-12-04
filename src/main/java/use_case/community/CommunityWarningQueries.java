package use_case.community;

import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;

import java.util.List;

/** Read-only lists used by the community warning and review forms. */
public interface CommunityWarningQueries {
    List<TriggerCategory> listCategories();

    List<TriggerWarning> findWarningsByMediaId(String mediaId);

    List<WarningComment> findCommentsByWarningId(String warningId);
}
