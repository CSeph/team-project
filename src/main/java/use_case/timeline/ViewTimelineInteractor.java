package use_case.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.LocationBound;
import entity.warning.TriggerWarningEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import use_case.account.TriggerPreferencesDataAccessInterface;

/**
 * Interactor for UC 7 (View Consolidated Trigger Timeline).
 */
public class ViewTimelineInteractor implements ViewTimelineInputBoundary {
  private final TimelineDataAccess timelineDataAccess;
  private final TriggerPreferencesDataAccessInterface preferencesDataAccess;
  private final WarningConsolidator warningConsolidator;
  private final TimelineOutputBoundary timelinePresenter;
  private final Map<String, List<ConsolidatedTriggerWarning>> loadedTimelines =
      new ConcurrentHashMap<>();
  private Map<TriggerCategory, SeverityThreshold> activeSensitivity = Map.of();

  /**
   * Creates the timeline interactor with its required persistence, consolidation, and output ports.
   *
   * @param timelineDataAccess data access port for stored timelines and raw warnings
   * @param preferencesDataAccess data access port for user saved trigger preferences
   * @param warningConsolidator consolidation algorithm strategy
   * @param timelinePresenter output port updating the timeline view model
   */
  public ViewTimelineInteractor(
      TimelineDataAccess timelineDataAccess,
      TriggerPreferencesDataAccessInterface preferencesDataAccess,
      WarningConsolidator warningConsolidator,
      TimelineOutputBoundary timelinePresenter) {
    this.timelineDataAccess =
        Objects.requireNonNull(timelineDataAccess, "timelineDataAccess must not be null");
    this.preferencesDataAccess =
        Objects.requireNonNull(preferencesDataAccess, "preferencesDataAccess must not be null");
    this.warningConsolidator =
        Objects.requireNonNull(warningConsolidator, "warningConsolidator must not be null");
    this.timelinePresenter =
        Objects.requireNonNull(timelinePresenter, "timelinePresenter must not be null");
  }

  @Override
  public void loadTimeline(String mediaId, String username) {
    if (mediaId == null || mediaId.isBlank()) {
      timelinePresenter.presentError("Select a media item to view its trigger timeline.");
      return;
    }

    try {
      // Read the shared source rows on each open so other accounts' reports are immediately
      // visible. The persisted timeline is only an optimization; it cannot block display.
      final List<ConsolidatedTriggerWarning> warnings = fetchCurrentTimeline(mediaId);
      final Set<TriggerCategory> categories = new java.util.HashSet<>();
      final Map<TriggerCategory, SeverityThreshold> thresholds = new HashMap<>();
      if (username != null && !username.isBlank()) {
        try {
          final List<TriggerPreference> preferences =
              preferencesDataAccess.getPreferences(username);
          if (preferences != null) {
            for (TriggerPreference preference : preferences) {
              if (preference != null && preference.isSelected()) {
                categories.add(preference.getCategory());
                thresholds.put(preference.getCategory(), preference.getSeverityThreshold());
              }
            }
          }
        } catch (RuntimeException ignored) {
          categories.clear();
          thresholds.clear();
        }
      }
      activeSensitivity = Map.copyOf(thresholds);

      final List<ConsolidatedTriggerWarning> filtered = new ArrayList<>();
      for (ConsolidatedTriggerWarning warning : warnings) {
        if (isProviderWarning(warning)) {
          filtered.add(warning);
          continue;
        }
        final SeverityThreshold threshold = thresholds.get(warning.getCategory());
        warning.setLocationBound(boundFor(threshold));
        if ((categories.isEmpty() || categories.contains(warning.getCategory()))
            && (threshold == null
                || warning.getSeverity().ordinal() >= threshold.ordinal())) {
          filtered.add(warning);
        }
      }
      timelinePresenter.presentTimeline(
          mediaId,
          filtered,
          categories,
          null,
          warnings.size(),
          warningTypeCount(warnings));
    } catch (RuntimeException exception) {
      timelinePresenter.presentError(loadErrorMessage(exception));
    }
  }

  @Override
  public void applyFilter(
      String mediaId, Set<TriggerCategory> categories, SeverityThreshold minSeverity) {
    if (mediaId == null || mediaId.isBlank()) {
      timelinePresenter.presentError("Select a media item to view its trigger timeline.");
      return;
    }

    try {
      List<ConsolidatedTriggerWarning> warnings = loadedTimelines.get(mediaId);
      if (warnings == null) {
        warnings = fetchCurrentTimeline(mediaId);
      }
      final Set<TriggerCategory> activeCategories =
          categories == null ? Set.of() : Set.copyOf(categories);
      final List<ConsolidatedTriggerWarning> filtered = new ArrayList<>();
      for (ConsolidatedTriggerWarning warning : warnings) {
        warning.setLocationBound(boundFor(activeSensitivity.get(warning.getCategory())));
        if (isProviderWarning(warning)
            || (categories == null || activeCategories.contains(warning.getCategory()))
            && (minSeverity == null
                || warning.getSeverity().ordinal() >= minSeverity.ordinal())) {
          filtered.add(warning);
        }
      }
      timelinePresenter.presentTimeline(
          mediaId,
          filtered,
          activeCategories,
          minSeverity,
          warnings.size(),
          warningTypeCount(warnings));
    } catch (RuntimeException exception) {
      timelinePresenter.presentError(loadErrorMessage(exception));
    }
  }

  private List<ConsolidatedTriggerWarning> fetchCurrentTimeline(String mediaId) {
    final List<TriggerWarningEntry> userReports = new ArrayList<>();
    final List<TriggerWarningEntry> providerReports = new ArrayList<>();
    for (TriggerWarningEntry entry : timelineDataAccess.getRawWarnings(mediaId)) {
      if ("doesthedogdie".equalsIgnoreCase(entry.getSource())) {
        providerReports.add(entry);
      } else {
        userReports.add(entry);
      }
    }
    final List<ConsolidatedTriggerWarning> consolidated = new ArrayList<>();
    if (!userReports.isEmpty()) {
      consolidated.addAll(warningConsolidator.consolidate(userReports));
    }
    if (!providerReports.isEmpty()) {
      consolidated.addAll(warningConsolidator.consolidate(providerReports));
    }
    final List<ConsolidatedTriggerWarning> snapshot = List.copyOf(consolidated);
    loadedTimelines.put(mediaId, snapshot);
    try {
      timelineDataAccess.saveTimeline(mediaId, snapshot);
    } catch (RuntimeException ignored) {
      // Keep the freshly fetched timeline visible even when the optional cache is unavailable.
    }
    return snapshot;
  }

  private static boolean isProviderWarning(ConsolidatedTriggerWarning warning) {
    return warning.getContributingWarningIds() != null
        && !warning.getContributingWarningIds().isEmpty()
        && warning.getContributingWarningIds().stream()
            .allMatch(id -> id != null && id.startsWith("external-"));
  }

  private static LocationBound boundFor(SeverityThreshold sensitivity) {
    if (sensitivity == SeverityThreshold.LOW) {
      return LocationBound.TIGHTEST;
    }
    if (sensitivity == SeverityThreshold.HIGH) {
      return LocationBound.WIDEST;
    }
    return LocationBound.AVERAGE;
  }

  private static int warningTypeCount(List<ConsolidatedTriggerWarning> warnings) {
    return (int) warnings.stream()
        .map(ConsolidatedTriggerWarning::getCategory)
        .distinct()
        .count();
  }

  private static String loadErrorMessage(RuntimeException exception) {
    final String detail = exception.getMessage();
    return detail == null || detail.isBlank()
        ? "The trigger timeline could not be loaded."
        : "The trigger timeline could not be loaded: " + detail;
  }
}
