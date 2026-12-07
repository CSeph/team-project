package entity.warning;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TriggerLocation;

/**
 * Unified contract for all trigger warnings in the application, covering both individual entries
 * ({@link TriggerWarningEntry}) and algorithm-generated warnings ({@link
 * ConsolidatedTriggerWarning}).
 */
public interface TriggerWarning {
  /**
   * Returns the unique warning identifier.
   *
   * @return warning ID
   */
  String getId();

  /**
   * Returns the identifier of the media item this warning belongs to.
   *
   * @return media ID
   */
  String getMediaId();

  /**
   * Returns the trigger category for this warning.
   *
   * @return trigger category
   */
  TriggerCategory getCategory();

  /**
   * Returns the severity threshold for this warning.
   *
   * @return severity rating
   */
  SeverityThreshold getSeverity();

  /**
   * Returns the location of this warning inside the media item.
   *
   * @return trigger location
   */
  TriggerLocation getLocation();

  /**
   * Returns the human-readable description of the trigger event.
   *
   * @return trigger description
   */
  String getDescription();
}
