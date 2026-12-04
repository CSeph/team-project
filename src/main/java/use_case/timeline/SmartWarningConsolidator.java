package use_case.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import entity.TriggerCategory;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import java.util.ArrayList;
import java.util.List;

/**
 * Consolidates raw {@link TriggerWarningEntry} reports using location/content clustering and an
 * agreement-first weighted combination with Bayesian-smoothed reviews.
 */
public class SmartWarningConsolidator implements WarningConsolidator {
  public static final long DEFAULT_MAX_GAP_MILLIS = 60_000L;
  public static final double DEFAULT_MIN_TEXT_SIMILARITY = 0.25;
  public static final double REVIEW_PRIOR_WEIGHT = 4.0;
  public static final int REPORT_CAP_FOR_FULL_COUNT = 5;
  public static final int REVIEW_CAP_FOR_FULL_WEIGHT = 5;
  public static final double MAX_REVIEW_CONFIDENCE_WEIGHT = 0.25;

  private final long maxGapMillis;
  private final double minTextSimilarity;

  /**
   * Creates a consolidator with default clustering thresholds.
   */
  public SmartWarningConsolidator() {
    this(DEFAULT_MAX_GAP_MILLIS, DEFAULT_MIN_TEXT_SIMILARITY);
  }

  /**
   * Creates a consolidator with explicit clustering thresholds for testing and tuning.
   *
   * @param maxGapMillis maximum allowed millisecond gap when merging {@code TimeSpanLocation} items
   * @param minTextSimilarity minimum description token overlap in {@code [0.0, 1.0]}
   */
  public SmartWarningConsolidator(long maxGapMillis, double minTextSimilarity) {
    if (maxGapMillis < 0) {
      throw new IllegalArgumentException("maxGapMillis must be non-negative.");
    }
    this.maxGapMillis = maxGapMillis;
    this.minTextSimilarity = minTextSimilarity;
  }

  @Override
  public List<ConsolidatedTriggerWarning> consolidate(List<TriggerWarningEntry> entries) {
    if (entries == null || entries.isEmpty()) {
      return List.of();
    }

    final Map<PartitionKey, List<TriggerWarningEntry>> partitions = partition(entries);
    throw new UnsupportedOperationException("TODO: implement SmartWarningConsolidator.consolidate");
  }
    // TODO(consolidation-3): Within each timed partition, sort by startMillis then endMillis and
    //   split into clusters whenever ANY split condition holds:
    //     a) gap between current entry's startMillis and cluster's maxEndMillis > maxGapMillis,
    //     b) severity differs from cluster entries by >= 2 levels (e.g., LOW vs HIGH), or
    //     c) both descriptions are non-empty and Jaccard token similarity < minTextSimilarity.
    //
    // TODO(consolidation-4): Compute per-entry weights within each cluster:
    //   1. Smoothed review score rev_i = (a_i + 0.5 * REVIEW_PRIOR_WEIGHT)
    //                                    / (m_i + REVIEW_PRIOR_WEIGHT),
    //      where a_i = count of GOOD/ACCURATE checks and m_i = total non-null checks in reviews.
    //      Map into bounded factor r_i = 0.5 + 0.5 * rev_i (in [0.5, 1.0]; 0 reviews => 0.75).
    //   2. Agreement score a_agree_i in [0.2, 1.0] measuring how closely entry i's location
    //      and severity match the rest of the cluster (1.0 when cluster size is 1).
    //   3. Combined entry weight w_i = 0.60 * a_agree_i + 0.40 * r_i (normalized across cluster).
    //      Because r_i is bounded and smoothed, 0 reviews => agreement drives weights, and 1
    //      singular review cannot overpower cluster agreement.
    //
    // TODO(consolidation-5): Combine weighted cluster fields into one ConsolidatedTriggerWarning:
    //   - TimeSpanLocation: weighted mean of startMillis and endMillis (preferring entries with
    //     GOOD startTiming/endTiming reviews via the same smoothed prior; clamp start <= end).
    //   - Severity: rounded weighted ordinal across SeverityThreshold values.
    //   - Description: description of the entry with the highest combined weight w_i.
    //   - Confidence score (0..100):
    //       S_count = min(1.0, cluster.size() / (double) REPORT_CAP_FOR_FULL_COUNT)
    //       S_agree = cluster location + severity agreement in [0, 1]
    //       S_base = 0.50 * S_count + 0.50 * S_agree
    //       S_review = (a_cluster + 0.5 * REVIEW_PRIOR_WEIGHT) / (m_cluster + REVIEW_PRIOR_WEIGHT)
    //       w_rev = MAX_REVIEW_CONFIDENCE_WEIGHT
    //               * min(1.0, totalReviewsInCluster / (double) REVIEW_CAP_FOR_FULL_WEIGHT)
    //       confidence = round(clamp(100 * ((1 - w_rev) * S_base + w_rev * S_review), 0, 100))
    //
    // TODO(consolidation-6): Sort final warnings deterministically (specified TimeSpanLocations by
    //   startMillis first, then remaining warnings) and return List.copyOf(result)

  private static Map<PartitionKey, List<TriggerWarningEntry>> partition(
          List<TriggerWarningEntry> entries) {
    final Map<PartitionKey, List<TriggerWarningEntry>> partitions = new LinkedHashMap<>();
    for (TriggerWarningEntry entry : entries) {
      final PartitionKey key = new PartitionKey(
              entry.getMediaId(), entry.getCategory(), entry.getLocation().isSpecified()
      );
      partitions.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
    }
    return partitions;
  }

  private static final class PartitionKey {
    private final String mediaId;
    private final TriggerCategory category;
    private final boolean specified;

    private PartitionKey(String mediaId, TriggerCategory category, boolean specified) {
      this.mediaId = mediaId;
      this.category = category;
      this.specified = specified;
    }

    @Override
    public boolean equals(Object obj) {
      if (this == obj) {
        return true;
      }
      if (!(obj instanceof PartitionKey)) {
        return false;
      }
      final PartitionKey other = (PartitionKey) obj;
      return specified == other.specified
              && mediaId.equals(other.mediaId)
              && category == other.category;
    }

    @Override
    public int hashCode() {
      return Objects.hash(mediaId, category, specified);
    }
  }
}
