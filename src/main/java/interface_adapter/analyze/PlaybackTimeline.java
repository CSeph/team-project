package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Applies the user's warning responses to the subtitle timeline: decides, for any moment,
 * which caption to show, and when playback must pause to ask the user what to do.
 * <ul>
 *   <li>Warn: pause before the trigger and let the user watch, skip or mute it.</li>
 *   <li>Skip: pause and skip by default, with the option to watch anyway.</li>
 *   <li>Mute: no pause; the caption is hidden while it plays.</li>
 * </ul>
 * Detections the user rejected are ignored. Choices made during playback are remembered.
 */
public final class PlaybackTimeline {

    /** What to do with one caption. Ordered from weakest to strongest. */
    public enum Action { NONE, WARN, MUTE, SKIP }

    /** How long before a trigger the warning countdown appears. */
    static final long WARNING_LEAD_MILLIS = 3000;

    /** One detection inside a caption, and what the user wants done about it. */
    public static final class Trigger {
        private final int detectionIndex;
        private final Action action;
        private final String category;

        public Trigger(int detectionIndex, Action action, String category) {
            this.detectionIndex = detectionIndex;
            this.action = action;
            this.category = category;
        }
    }

    /** One caption on the timeline and the detections in it. */
    public static final class Item {
        private final long start;
        private final long end;
        private final String text;
        private final List<Trigger> triggers;

        public Item(long start, long end, String text, List<Trigger> triggers) {
            this.start = start;
            this.end = end;
            this.text = text;
            this.triggers = List.copyOf(triggers);
        }

        public long getStart() {
            return start;
        }

        /** The strongest action among this caption's detections. */
        Action defaultAction() {
            Action strongest = Action.NONE;
            for (Trigger trigger : triggers) {
                if (trigger.action.compareTo(strongest) > 0) {
                    strongest = trigger.action;
                }
            }
            return strongest;
        }

        String categories() {
            Set<String> names = new LinkedHashSet<>();
            for (Trigger trigger : triggers) {
                names.add(trigger.category);
            }
            return String.join(", ", names);
        }

        List<Integer> detectionIndexes() {
            List<Integer> indexes = new ArrayList<>();
            for (Trigger trigger : triggers) {
                indexes.add(trigger.detectionIndex);
            }
            return indexes;
        }

        Item without(Set<Integer> rejected) {
            List<Trigger> kept = new ArrayList<>();
            for (Trigger trigger : triggers) {
                if (!rejected.contains(trigger.detectionIndex)) {
                    kept.add(trigger);
                }
            }
            return new Item(start, end, text, kept);
        }
    }

    /** A question to ask the user before a trigger plays. */
    public static final class Prompt {
        private final int itemIndex;
        private final long start;
        private final String categories;
        private final Action defaultAction;
        private final List<Integer> detectionIndexes;

        Prompt(int itemIndex, long start, String categories, Action defaultAction, List<Integer> detectionIndexes) {
            this.itemIndex = itemIndex;
            this.start = start;
            this.categories = categories;
            this.defaultAction = defaultAction;
            this.detectionIndexes = List.copyOf(detectionIndexes);
        }

        public int getItemIndex() {
            return itemIndex;
        }

        public long getStart() {
            return start;
        }

        public String getCategories() {
            return categories;
        }

        /** WARN (choose watch, skip or mute) or SKIP (skip unless the user overrides). */
        public Action getDefaultAction() {
            return defaultAction;
        }

        /** Positions of these detections in the results table, for rejecting them. */
        public List<Integer> getDetectionIndexes() {
            return detectionIndexes;
        }
    }

    private final List<Item> allItems;
    private final List<Item> items;
    private final Set<Integer> rejected;
    private final Map<Integer, Action> decisions;

    public PlaybackTimeline(List<Item> items) {
        this(items, Set.of(), Map.of());
    }

    private PlaybackTimeline(List<Item> allItems, Set<Integer> rejected, Map<Integer, Action> decisions) {
        this.allItems = List.copyOf(allItems);
        this.rejected = Set.copyOf(rejected);
        this.decisions = Map.copyOf(decisions);
        List<Item> effective = new ArrayList<>();
        for (Item item : allItems) {
            effective.add(item.without(rejected));
        }
        this.items = effective;
    }

    public static PlaybackTimeline empty() {
        return new PlaybackTimeline(List.of());
    }

    /**
     * @param rejectedDetections positions (in the results table) of the detections the user rejected
     * @return the same timeline, ignoring those detections
     */
    public PlaybackTimeline withRejected(Set<Integer> rejectedDetections) {
        return new PlaybackTimeline(allItems, rejectedDetections, decisions);
    }

    /** Remembers what the user chose for one trigger: NONE (watch), SKIP or MUTE. */
    public PlaybackTimeline withDecision(int itemIndex, Action action) {
        Map<Integer, Action> updated = new HashMap<>(decisions);
        updated.put(itemIndex, action);
        return new PlaybackTimeline(allItems, rejected, updated);
    }

    /** Copies the choices already made in {@code other}, for example after a reject updates the timeline. */
    public PlaybackTimeline withDecisionsFrom(PlaybackTimeline other) {
        return new PlaybackTimeline(allItems, rejected, other.decisions);
    }

    public long getDurationMillis() {
        return items.isEmpty() ? 0 : items.get(items.size() - 1).end;
    }

    /** Captions that still have a trigger, with what will happen, for markers on the seek bar. */
    public List<Item> getTriggerItems() {
        List<Item> triggers = new ArrayList<>();
        for (Item item : items) {
            if (item.defaultAction() != Action.NONE) {
                triggers.add(item);
            }
        }
        return triggers;
    }

    /** The action that will happen for this caption once all choices are taken into account. */
    public Action actionOf(Item item) {
        int index = items.indexOf(item);
        return effectiveAction(index);
    }

    private Action effectiveAction(int index) {
        Item item = items.get(index);
        if (item.defaultAction() == Action.NONE) {
            return Action.NONE;
        }
        return decisions.getOrDefault(index, item.defaultAction());
    }

    private boolean needsPrompt(int index) {
        Action action = items.get(index).defaultAction();
        return (action == Action.WARN || action == Action.SKIP) && !decisions.containsKey(index);
    }

    /**
     * @return the first trigger that starts after {@code fromMillis} and by {@code toMillis} and still
     *         needs the user's choice, or null if playback can continue
     */
    public Prompt nextPrompt(long fromMillis, long toMillis) {
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            if (item.start > fromMillis && item.start <= toMillis && needsPrompt(i)) {
                return new Prompt(i, item.start, item.categories(), item.defaultAction(), item.detectionIndexes());
            }
        }
        return null;
    }

    public PlaybackFrame frameAt(long millis) {
        int current = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).start <= millis && millis < items.get(i).end) {
                current = i;
                break;
            }
        }
        if (current < 0) {
            return new PlaybackFrame("", upcomingWarning(millis), PlaybackFrame.NO_SKIP);
        }

        Item item = items.get(current);
        Action action = effectiveAction(current);
        if (action == Action.SKIP) {
            return new PlaybackFrame("", "Skipped: " + item.categories(), item.end);
        }
        if (action == Action.MUTE) {
            return new PlaybackFrame("[muted]", "Muted: " + item.categories(), PlaybackFrame.NO_SKIP);
        }
        if (action == Action.WARN) {
            return new PlaybackFrame(item.text, "Warning: " + item.categories(), PlaybackFrame.NO_SKIP);
        }
        return new PlaybackFrame(item.text, upcomingWarning(millis), PlaybackFrame.NO_SKIP);
    }

    private String upcomingWarning(long millis) {
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            long untilStart = item.start - millis;
            if (effectiveAction(i) == Action.WARN && untilStart > 0 && untilStart <= WARNING_LEAD_MILLIS) {
                long seconds = (untilStart + 999) / 1000;
                return "Warning: " + item.categories() + " in " + seconds + "s";
            }
        }
        return "";
    }
}
