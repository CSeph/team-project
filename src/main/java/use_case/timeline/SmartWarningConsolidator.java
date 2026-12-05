package use_case.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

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

  private static final int SEVERITY_SPLIT_LEVELS = 2;
  private static final double MIN_AGREEMENT = 0.2;
  private static final double AGREEMENT_SHARE = 0.60;
  private static final double REVIEW_SHARE = 0.40;
  private static final double PAIR_LOCATION_SHARE = 0.50;
  private static final LocationMergeRule DEFAULT_RULE = new WeightedMeanLocationRule();
  private static final Comparator<TriggerWarning> BY_LOCATION_THEN_ID =
          Comparator.comparing(TriggerWarning::getLocation).thenComparing(TriggerWarning::getId);
  private static final Comparator<TriggerWarning> RESULT_ORDER =
          Comparator.comparing(TriggerWarning::getMediaId)
                  .thenComparing(TriggerWarning::getLocation)
                  .thenComparing(TriggerWarning::getId);

  private final long maxGapMillis;
  private final double minTextSimilarity;
  private final Function<TriggerCategory, LocationMergeRule> locationRules;

  /**
   * Creates a consolidator with default clustering thresholds and the weighted-mean location rule.
   */
  public SmartWarningConsolidator() {
    this(DEFAULT_MAX_GAP_MILLIS, DEFAULT_MIN_TEXT_SIMILARITY);
  }

  /**
   * Creates a consolidator with explicit clustering thresholds and the weighted-mean location rule.
   *
   * @param maxGapMillis maximum allowed millisecond gap when merging {@code TimeSpanLocation} items
   * @param minTextSimilarity minimum description token overlap in {@code [0.0, 1.0]}
   */
  public SmartWarningConsolidator(long maxGapMillis, double minTextSimilarity) {
    this(maxGapMillis, minTextSimilarity, category -> DEFAULT_RULE);
  }

  /**
   * Creates a consolidator using the default thresholds and a per-category location merge rule.
   *
   * @param locationRules chooses how to merge cluster locations for each trigger category
   */
  public SmartWarningConsolidator(Function<TriggerCategory, LocationMergeRule> locationRules) {
    this(DEFAULT_MAX_GAP_MILLIS, DEFAULT_MIN_TEXT_SIMILARITY, locationRules);
  }

  /**
   * Creates a consolidator with explicit thresholds and a per-category location merge rule.
   *
   * @param maxGapMillis maximum allowed millisecond gap when merging {@code TimeSpanLocation} items
   * @param minTextSimilarity minimum description token overlap in {@code [0.0, 1.0]}
   * @param locationRules chooses how to merge cluster locations for each trigger category
   */
  public SmartWarningConsolidator(
          long maxGapMillis,
          double minTextSimilarity,
          Function<TriggerCategory, LocationMergeRule> locationRules) {
    if (maxGapMillis < 0) {
      throw new IllegalArgumentException("maxGapMillis must be non-negative.");
    }
    this.maxGapMillis = maxGapMillis;
    this.minTextSimilarity = minTextSimilarity;
    this.locationRules = Objects.requireNonNull(locationRules, "locationRules must not be null");
  }

  /**
   * Turns raw reports into consolidated warnings, one per group of reports describing the same event.
   *
   * @param entries raw reports; may be null or empty
   * @return an unmodifiable list of consolidated warnings, sorted by media and location
   */
  @Override
  public List<ConsolidatedTriggerWarning> consolidate(List<TriggerWarningEntry> entries) {
    if (entries == null || entries.isEmpty()) {
      return List.of();
    }

    final Map<PartitionKey, List<TriggerWarningEntry>> partitions = partition(entries);
    final List<ConsolidatedTriggerWarning> result = new ArrayList<>();

    for (Map.Entry<PartitionKey, List<TriggerWarningEntry>> bucket : partitions.entrySet()) {
      final List<TriggerWarningEntry> group = new ArrayList<>(bucket.getValue());
      group.sort(BY_LOCATION_THEN_ID);
      if (bucket.getKey().specified) {
        for (List<TriggerWarningEntry> cluster : splitIntoClusters(group)) {
          result.add(buildWarning(cluster));
        }
      } else {
        result.add(buildWarning(group));
      }
    }

    result.sort(RESULT_ORDER);
    return List.copyOf(result);
  }

  /**
   * Groups reports so that only reports that could describe the same event are compared.
   *
   * @param entries the raw reports
   * @return a map from partition key to the reports with that key, in original order
   */
  private static Map<PartitionKey, List<TriggerWarningEntry>> partition(
          List<TriggerWarningEntry> entries) {
    final Map<PartitionKey, List<TriggerWarningEntry>> partitions = new LinkedHashMap<>();
    for (TriggerWarningEntry entry : entries) {
      final PartitionKey key =
              new PartitionKey(
                      entry.getMediaId(), entry.getCategory(), entry.getLocation().isSpecified());
      partitions.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
    }
    return partitions;
  }

  /**
   * Identifies one partition: media item, trigger category, and whether the report has a
   * specific location. Used as a map key, so it defines equals and hashCode.
   */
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
              && category.equals(other.category);
    }

    @Override
    public int hashCode() {
      return Objects.hash(mediaId, category, specified);
    }
  }

  /**
   * Splits sorted timed reports into clusters of reports that describe the same event.
   *
   * @param sorted timed reports sorted by location
   * @return the clusters, in order
   */
  private List<List<TriggerWarningEntry>> splitIntoClusters(List<TriggerWarningEntry> sorted) {
    final List<List<TriggerWarningEntry>> clusters = new ArrayList<>();
    List<TriggerWarningEntry> current = null;
    long clusterMaxEnd = 0L;

    for (TriggerWarningEntry entry : sorted) {
      final TimeSpanLocation span = ConsolidationHelpers.asSpan(entry);
      if (current != null && belongsToCluster(entry, current, clusterMaxEnd)) {
        current.add(entry);
        clusterMaxEnd = Math.max(clusterMaxEnd, span.getEndMillis());
      } else {
        current = new ArrayList<>();
        current.add(entry);
        clusters.add(current);
        clusterMaxEnd = span.getEndMillis();
      }
    }
    return clusters;
  }

  /**
   * Decides whether a report describes the same event as the open cluster, based on time gap,
   * severity difference, and description similarity
   *
   * @param entry the next report
   * @param cluster the reports already in the cluster
   * @param clusterMaxEnd the latest end time in the cluster, in milliseconds
   * @return true if the report should join the cluster
   */
  private boolean belongsToCluster(
          TriggerWarningEntry entry, List<TriggerWarningEntry> cluster, long clusterMaxEnd) {
    final long gap = ConsolidationHelpers.asSpan(entry).getStartMillis() - clusterMaxEnd;

    if (gap > maxGapMillis) {
      return false;
    }
    if (severityConflicts(entry, cluster)) {
      return false;
    }

    final boolean overlapsCluster = gap <= 0;
    return overlapsCluster || !descriptionConflicts(entry, cluster);
  }

  /**
   * Checks whether the report's severity is 2 or more levels away from any report in the cluster.
   * @param entry the report being consolidated
   * @param cluster the reports already in the cluster
   * @return true if any cluster member's severity is too far from the report's
   */
  private static boolean severityConflicts(
          TriggerWarningEntry entry, List<TriggerWarningEntry> cluster) {
    for (TriggerWarningEntry other : cluster) {
      final int difference =
              Math.abs(entry.getSeverity().ordinal() - other.getSeverity().ordinal());
      if (difference >= SEVERITY_SPLIT_LEVELS) {
        return true;
      }
    }
    return false;
  }

  /**
   * Checks whether the report's description clearly disagrees with the cluster, by comparing it to
   * the most similar description in the cluster.
   *
   * @param entry the report being considered
   * @param cluster the reports already in the cluster
   * @return true if descriptions were compared and even the closest match is below the threshold
   */
  private boolean descriptionConflicts(
          TriggerWarningEntry entry, List<TriggerWarningEntry> cluster) {
    final Set<String> mine = tokens(entry.getDescription());
    if (mine.isEmpty()) {
      return false;
    }
    boolean comparedAny = false;
    double bestSimilarity = 0.0;
    for (TriggerWarningEntry other : cluster) {
      final Set<String> theirs = tokens(other.getDescription());
      if (theirs.isEmpty()) {
        continue;
      }
      comparedAny = true;
      bestSimilarity = Math.max(bestSimilarity, jaccard(mine, theirs));
    }
    return comparedAny && bestSimilarity < minTextSimilarity;
  }

  /**
   * Splits text into distinct lowercase words.
   *
   * @param text the text to split
   * @return the set of words; empty if the text has none
   */
  private static Set<String> tokens(String text) {
    final Set<String> tokens = new HashSet<>();
    for (String token : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
      if (!token.isEmpty()) {
        tokens.add(token);
      }
    }
    return tokens;
  }

  /**
   * Computes Jaccard similarity; shared words divided by total distinct words.
   *
   * @param a the first non-empty word set
   * @param b the second non-empty word set
   * @return similarity from 0.0 (nothing shared) to 1.0 (identical)
   */
  private static double jaccard(Set<String> a, Set<String> b) {
    final Set<String> intersection = new HashSet<>(a);
    intersection.retainAll(b);
    final int union = a.size() + b.size() - intersection.size();
    return (double) intersection.size() / union;
  }

  /** For each entry: scores how closely it matches the others in its cluster, in [0, 1]. */
  private static double[] rawAgreement(List<TriggerWarningEntry> cluster) {
    final int n = cluster.size();
    final double[] raw = new double[n];
    if (n == 1) {
      raw[0] = 1.0;
      return raw;
    }
    for (int i = 0; i < n; i++) {
      double sum = 0.0;
      for (int j = 0; j < n; j++) {
        if (i != j) {
          sum += pairAgreement(cluster.get(i), cluster.get(j));
        }
      }
      raw[i] = sum / (n - 1);
    }
    return raw;
  }

  /** Scores how closely two reports match: half from location, half from severity, in [0, 1] */
  private static double pairAgreement(TriggerWarningEntry a, TriggerWarningEntry b) {
    return PAIR_LOCATION_SHARE * locationAgreement(a.getLocation(), b.getLocation())
            + (1.0 - PAIR_LOCATION_SHARE) * severityAgreement(a.getSeverity(), b.getSeverity());
  }

  /** Scores how much two locations overlap: shared time divided by the whole time range covered. */
  private static double locationAgreement(TriggerLocation a, TriggerLocation b) {
    if (a instanceof TimeSpanLocation && b instanceof TimeSpanLocation) {
      final TimeSpanLocation x = (TimeSpanLocation) a;
      final TimeSpanLocation y = (TimeSpanLocation) b;
      final long overlap =
              Math.max(
                      0L,
                      Math.min(x.getEndMillis(), y.getEndMillis())
                              - Math.max(x.getStartMillis(), y.getStartMillis()));
      final long union =
              Math.max(x.getEndMillis(), y.getEndMillis())
                      - Math.min(x.getStartMillis(), y.getStartMillis());
      return union == 0L ? 1.0 : (double) overlap / union;
    }
    return 1.0; // untimed entries all "agree" on location (they have none)
  }

  /** Scores how close two severities are: 1.0 if equal, 0.0 for the lowest against the highest. */
  private static double severityAgreement(SeverityThreshold a, SeverityThreshold b) {
    final int maxDifference = Math.max(1, SeverityThreshold.values().length - 1);
    return 1.0 - (double) Math.abs(a.ordinal() - b.ordinal()) / maxDifference;
  }

  /**
   * Computes each report's share of influence in its cluster: 60% agreement, 40% review score,
   * normalized so the weights add up to 1.
   *
   * @param cluster the reports in one cluster
   * @param agreement each report's agreement score, in cluster order
   * @return one weight per report, in cluster order, summing to 1
   */
  private static double[] computeWeights(List<TriggerWarningEntry> cluster, double[] agreement) {
    final double[] weights = new double[cluster.size()];
    double total = 0.0;

    for (int i = 0; i < weights.length; i++) {
      final int[] checks = ConsolidationHelpers.reviewChecks(cluster.get(i));
      weights[i] =
              AGREEMENT_SHARE * Math.max(MIN_AGREEMENT, agreement[i])
                      + REVIEW_SHARE * ConsolidationHelpers.reviewFactor(checks[0], checks[1]);
      total += weights[i];
    }

    for (int i = 0; i < weights.length; i++) {
      weights[i] /= total;
    }

    return weights;
  }

  /**
   * Merges one cluster of reports into a single consolidated warning.
   *
   * @param cluster the reports to merge; must not be empty
   * @return the consolidated warning
   */
  private ConsolidatedTriggerWarning buildWarning(List<TriggerWarningEntry> cluster) {
    final double[] agreement = rawAgreement(cluster);
    final double[] weights = computeWeights(cluster, agreement);
    final TriggerWarningEntry first = cluster.get(0);
    final List<String> ids = new ArrayList<>();
    for (TriggerWarningEntry entry : cluster) {
      ids.add(entry.getId());
    }
    final TriggerLocation tightest;
    final TriggerLocation widest;
    final TriggerLocation average;
    final TriggerLocation selected;
    if (first.getLocation().isSpecified()) {
      tightest = new TightestSpanLocationRule().merge(cluster, weights);
      widest = new WidestSpanLocationRule().merge(cluster, weights);
      average = new WeightedMeanLocationRule().merge(cluster, weights);
      selected = locationRules.apply(first.getCategory()).merge(cluster, weights);
    } else {
      tightest = first.getLocation();
      widest = first.getLocation();
      average = first.getLocation();
      selected = first.getLocation();
    }
    final ConsolidatedTriggerWarning result = new ConsolidatedTriggerWarning(
            "consolidated-" + first.getId(),
            first.getMediaId(),
            first.getCategory(),
            combineSeverity(cluster, weights),
            tightest,
            widest,
            average,
            pickDescription(cluster, weights),
            computeConfidence(cluster, agreement),
            ids);
    result.setLocation(selected);
    return result;
  }

  /** Computes the cluster's severity as the weighted average of its reports' severities, rounded. */
  private static SeverityThreshold combineSeverity(
          List<TriggerWarningEntry> cluster, double[] weights) {
    double weightedOrdinal = 0.0;
    for (int i = 0; i < cluster.size(); i++) {
      weightedOrdinal += weights[i] * cluster.get(i).getSeverity().ordinal();
    }
    final SeverityThreshold[] levels = SeverityThreshold.values();
    final int index = (int) Math.round(weightedOrdinal);
    return levels[Math.max(0, Math.min(levels.length - 1, index))];
  }

  /** Chooses the description of the report with the highest weight; ties go to the earliest report. */
  private static String pickDescription(List<TriggerWarningEntry> cluster, double[] weights) {
    int best = 0;
    for (int i = 1; i < weights.length; i++) {
      if (weights[i] > weights[best]) {
        best = i;
      }
    }
    return cluster.get(best).getDescription();
  }

  /** Computes a confidence score from 0 to 100 from the number of reports, how much they agree, and their reviews. */
  private static int computeConfidence(List<TriggerWarningEntry> cluster, double[] agreement) {
    double agreementSum = 0.0;
    for (double value : agreement) {
      agreementSum += value;
    }
    final double sAgree = agreementSum / agreement.length;
    final double sCount = Math.min(1.0, cluster.size() / (double) REPORT_CAP_FOR_FULL_COUNT);
    final double sBase = 0.50 * sCount + 0.50 * sAgree;

    int good = 0;
    int checks = 0;
    int reviews = 0;
    for (TriggerWarningEntry entry : cluster) {
      final int[] counts = ConsolidationHelpers.reviewChecks(entry);
      good += counts[0];
      checks += counts[1];
      reviews += entry.getReviews().size();
    }
    final double sReview = ConsolidationHelpers.smoothedReview(good, checks);
    final double reviewWeight =
            MAX_REVIEW_CONFIDENCE_WEIGHT
                    * Math.min(1.0, reviews / (double) REVIEW_CAP_FOR_FULL_WEIGHT);

    final double confidence = 100.0 * ((1.0 - reviewWeight) * sBase + reviewWeight * sReview);
    return (int) Math.round(Math.max(0.0, Math.min(100.0, confidence)));
  }
}
