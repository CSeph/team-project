package data_access.profile;

import java.util.List;

/**
 * Reads what the signed-in user has done in the community.
 *
 * <p>The profile depends on this small interface instead of the Supabase community class, so it can
 * be tested without a network and the storage can change without touching the profile (DIP, ISP).
 */
public interface MyCommunityActivitySource {

  /**
   * Loads the warnings the signed-in user added under their name.
   *
   * @return one activity per warning
   */
  List<CommunityActivity> findMyWarnings();

  /**
   * Loads the accuracy reviews the signed-in user gave on other people's warnings.
   *
   * @return one activity per review
   */
  List<CommunityActivity> findMyReviews();
}
