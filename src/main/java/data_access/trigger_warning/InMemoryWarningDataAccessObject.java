package data_access.trigger_warning;

import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import use_case.comment_on_warning.CommentOnWarningDataAccessInterface;
import use_case.community.CommunityWarningQueries;
import use_case.create_category.CreateCategoryDataAccessInterface;
import use_case.submit_warning.SubmitWarningDataAccessInterface;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Stores community categories, warnings and comments for the current application session. */
public final class InMemoryWarningDataAccessObject implements SubmitWarningDataAccessInterface,
        CreateCategoryDataAccessInterface, CommentOnWarningDataAccessInterface, CommunityWarningQueries {

    private final Map<String, TriggerCategory> categories = new LinkedHashMap<>();
    private final Map<String, TriggerWarning> warnings = new LinkedHashMap<>();
    private final Map<String, List<WarningComment>> comments = new LinkedHashMap<>();

    /**
     * Creates a DAO with the available trigger categories.
     *
     * @param initialCategories existing trigger categories
     */
    public InMemoryWarningDataAccessObject(Collection<TriggerCategory> initialCategories) {
        for (TriggerCategory category : initialCategories) {
            categories.put(key(category.getName()), category);
        }
    }

    /** Normalizes category names for case-insensitive lookup. */
    private static String key(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public synchronized Optional<TriggerCategory> findCategoryByName(String categoryName) {
        return categoryName == null ? Optional.empty() : Optional.ofNullable(categories.get(key(categoryName)));
    }

    @Override
    public synchronized boolean addCategoryIfAbsent(TriggerCategory category) {
        String name = key(category.getName());
        if (categories.containsKey(name)
                || categories.values().stream().anyMatch(existing -> name.equals(key(existing.getDisplayName())))) {
            return false;
        }
        categories.put(name, category);
        return true;
    }

    @Override
    public synchronized List<TriggerCategory> listCategories() {
        return List.copyOf(categories.values());
    }

    @Override
    public synchronized void saveWarning(TriggerWarning warning) {
        Objects.requireNonNull(warning, "warning");
        warnings.put(warning.getId(), warning);
    }

    /**
     * Finds a saved warning by its ID.
     *
     * @param warningId the warning ID
     * @return the saved warning, if present
     */
    public synchronized Optional<TriggerWarning> findWarningById(String warningId) {
        return Optional.ofNullable(warnings.get(warningId));
    }

    @Override
    public synchronized List<TriggerWarning> findWarningsByMediaId(String mediaId) {
        List<TriggerWarning> matches = new ArrayList<>();
        for (TriggerWarning warning : warnings.values()) {
            if (warning.getMediaId().equals(mediaId)) {
                matches.add(warning);
            }
        }
        return matches;
    }

    @Override
    public synchronized boolean addCommentIfWarningExists(WarningComment comment) {
        if (!warnings.containsKey(comment.getWarningId())) {
            return false;
        }
        comments.computeIfAbsent(comment.getWarningId(), id -> new ArrayList<>()).add(comment);
        return true;
    }

    @Override
    public synchronized List<WarningComment> findCommentsByWarningId(String warningId) {
        return List.copyOf(comments.getOrDefault(warningId, List.of()));
    }
}
