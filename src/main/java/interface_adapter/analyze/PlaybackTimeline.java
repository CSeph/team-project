package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies the user's warning responses to the subtitle timeline: decides, for any moment,
 * which caption to show, whether to warn, and whether to skip or mute.
 * Detections the user rejected are ignored.
 */
public final class PlaybackTimeline {

    /** What to do with one caption. Ordered from weakest to strongest. */
    public enum Action { NONE, WARN, MUTE, SKIP }

    /** How long before a trigger the warning banner appears. */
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
        public Action getAction() {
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

    private final List<Item> allItems;
    private final List<Item> items;

    public PlaybackTimeline(List<Item> items) {
        this(items, Set.of());
    }

    private PlaybackTimeline(List<Item> allItems, Set<Integer> rejected) {
        this.allItems = List.copyOf(allItems);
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
        return new PlaybackTimeline(allItems, Set.copyOf(rejectedDetections));
    }

    public long getDurationMillis() {
        return items.isEmpty() ? 0 : items.get(items.size() - 1).end;
    }

    /** Captions that still have a trigger, for drawing markers on the seek bar. */
    public List<Item> getTriggerItems() {
        List<Item> triggers = new ArrayList<>();
        for (Item item : items) {
            if (item.getAction() != Action.NONE) {
                triggers.add(item);
            }
        }
        return triggers;
    }

    public PlaybackFrame frameAt(long millis) {
        Item current = null;
        for (Item item : items) {
            if (item.start <= millis && millis < item.end) {
                current = item;
                break;
            }
        }

        Action action = current == null ? Action.NONE : current.getAction();
        if (action == Action.SKIP) {
            return new PlaybackFrame("", "Skipped: " + current.categories(), current.end);
        }
        if (action == Action.MUTE) {
            return new PlaybackFrame("[muted]", "Muted: " + current.categories(), PlaybackFrame.NO_SKIP);
        }
        if (action == Action.WARN) {
            return new PlaybackFrame(current.text, "Warning: " + current.categories(), PlaybackFrame.NO_SKIP);
        }

        String text = current == null ? "" : current.text;
        return new PlaybackFrame(text, upcomingWarning(millis), PlaybackFrame.NO_SKIP);
    }

    private String upcomingWarning(long millis) {
        for (Item item : items) {
            long untilStart = item.start - millis;
            if (item.getAction() == Action.WARN && untilStart > 0 && untilStart <= WARNING_LEAD_MILLIS) {
                long seconds = (untilStart + 999) / 1000;
                return "Warning: " + item.categories() + " in " + seconds + "s";
            }
        }
        return "";
    }
}
