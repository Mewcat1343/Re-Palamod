package net.mew.repalamod.content.lucky;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** The events of one kind of lucky block. Those of paladium and of endium share theirs, as do their Lucky Stats. */
public enum LuckyPool {
    PALADIUM, FINDIUM, BLACK, HALLOWEEN, CHRISTMAS, EASTER, MAY, JUNE, JULY, AUGUST, SEPTEMBER, MARCH, NOVEMBER;

    private final List<LuckyEvent> events = new ArrayList<>();

    static {
        LuckyEvents.load();
    }

    void add(LuckyEvent event) {
        events.add(event);
    }

    public List<LuckyEvent> events() {
        return Collections.unmodifiableList(events);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public LuckyEvent draw(RandomSource random, boolean onlyGood) {
        List<LuckyEvent> among = onlyGood ? events.stream().filter(event -> event.tone() == LuckyEvent.Tone.GOOD).toList() : events;
        double left = random.nextDouble() * among.stream().mapToDouble(LuckyEvent::weight).sum();
        for (LuckyEvent event : among) {
            left -= event.weight();
            if (left < 0) return event;
        }
        return among.get(among.size() - 1);
    }
}
