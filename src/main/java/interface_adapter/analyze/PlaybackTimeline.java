package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies the user's warning responses to the subtitle timeline: decides, for any moment,
 * which caption to show, whether to warn, and whether to skip or mute.
 */
public final class PlaybackTimeline {

    /** What to do with one caption. Ordered from weakest to strongest. */
    public enum Action { NONE, WARN, MUTE, SKIP }

    /** How long before a trigger the warning banner appears. */
    static final long WARNING_LEAD_MILLIS = 3000;

    /** One caption on the timeline and what to do with it. */
    public static final class Item {
        private final long start;
        private final long end;
        private final String text;
        private final Action action;
        private final String categories;

        public Item(long start, long end, String text, Action action, String categories) {
            this.start = start;
            this.end = end;
            this.text = text;
            this.action = action;
            this.categories = categories;
        }

        public long getStart() {
            return start;
        }

        public Action getAction() {
            return action;
        }
    }

    private final List<Item> items;

    public PlaybackTimeline(List<Item> items) {
        this.items = new ArrayList<>(items);
    }

    public static PlaybackTimeline empty() {
        return new PlaybackTimeline(List.of());
    }

    public long getDurationMillis() {
        return items.isEmpty() ? 0 : items.get(items.size() - 1).end;
    }

    /** Captions that have a trigger, for drawing markers on the seek bar. */
    public List<Item> getTriggerItems() {
        List<Item> triggers = new ArrayList<>();
        for (Item item : items) {
            if (item.action != Action.NONE) {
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

        if (current != null && current.action == Action.SKIP) {
            return new PlaybackFrame("", "Skipped: " + current.categories, current.end);
        }
        if (current != null && current.action == Action.MUTE) {
            return new PlaybackFrame("[muted]", "Muted: " + current.categories, PlaybackFrame.NO_SKIP);
        }
        if (current != null && current.action == Action.WARN) {
            return new PlaybackFrame(current.text, "Warning: " + current.categories, PlaybackFrame.NO_SKIP);
        }

        String text = current == null ? "" : current.text;
        return new PlaybackFrame(text, upcomingWarning(millis), PlaybackFrame.NO_SKIP);
    }

    private String upcomingWarning(long millis) {
        for (Item item : items) {
            long untilStart = item.start - millis;
            if (item.action == Action.WARN && untilStart > 0 && untilStart <= WARNING_LEAD_MILLIS) {
                long seconds = (untilStart + 999) / 1000;
                return "Warning: " + item.categories + " in " + seconds + "s";
            }
        }
        return "";
    }
}
