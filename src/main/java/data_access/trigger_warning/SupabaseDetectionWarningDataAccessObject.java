package data_access.trigger_warning;

import data_access.supabase.SupabaseAuthDataAccessObject;
import data_access.supabase.SupabaseSession;
import entity.TriggerWarning;
import java.net.URI;
import java.util.UUID;
import java.util.function.Supplier;
import use_case.save_detections.SaveDetectionsDataAccessInterface;

/**
 * Saves accepted detections as community trigger warnings in Supabase, for whoever is signed in.
 */
public class SupabaseDetectionWarningDataAccessObject implements SaveDetectionsDataAccessInterface {

  private final SupabaseAuthDataAccessObject auth;
  private final URI projectUrl;
  private final String publishableKey;
  private final Supplier<String> accessToken;

  /** Connects accepted-detection persistence to the authenticated Supabase warning store. */
  public SupabaseDetectionWarningDataAccessObject(
      SupabaseAuthDataAccessObject auth,
      URI projectUrl,
      String publishableKey,
      Supplier<String> accessToken) {
    this.auth = auth;
    this.projectUrl = projectUrl;
    this.publishableKey = publishableKey;
    this.accessToken = accessToken;
  }

  @Override
  public String getCurrentUserId() {
    SupabaseSession session = auth.getCurrentSession();
    return session == null ? null : session.getUserId();
  }

  /**
   * A warning ID that is already stored means an earlier attempt succeeded, so it is not saved
   * again.
   */
  @Override
  public void saveWarning(TriggerWarning warning) {
    new SupabaseCommunityWarningDataAccessObject(
            projectUrl, publishableKey, UUID.fromString(warning.getAuthorId()), accessToken)
        .saveWarningIfAbsent(warning);
  }
}
