package net.mew.repalamod.profile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The settings of a world. Once it exists, only the few {@link Toggle#isLive live} ones change: {@link Draft} is the editable form. */
public final class Profile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final Profile CLASSIC = Preset.CLASSIC.draft().build();

    private final String preset;
    private final Set<Toggle> disabled;
    private final Map<Rate, Double> rates;
    private final Map<Choice, Integer> choices;

    private Profile(Draft draft) {
        preset = draft.preset;
        disabled = EnumSet.copyOf(draft.disabled);
        rates = new EnumMap<>(draft.rates);
        choices = new EnumMap<>(draft.choices);
    }

    public String preset() {
        return preset;
    }

    public boolean is(Toggle toggle) {
        return !disabled.contains(toggle);
    }

    public double get(Rate rate) {
        return rates.getOrDefault(rate, 1.0D);
    }

    /** The place of the answer in {@link Choice#values}. */
    public int get(Choice choice) {
        return choices.getOrDefault(choice, 0);
    }

    public Draft draft() {
        Draft draft = new Draft(preset);
        for (Toggle toggle : Toggle.values()) draft.put(toggle, is(toggle));
        draft.rates.putAll(rates);
        draft.choices.putAll(choices);
        return draft;
    }

    public String toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("preset", preset);
        JsonObject toggles = new JsonObject();
        for (Toggle toggle : Toggle.values()) toggles.addProperty(toggle.id(), is(toggle));
        json.add("toggles", toggles);
        JsonObject numbers = new JsonObject();
        for (Rate rate : Rate.values()) numbers.addProperty(rate.id(), get(rate));
        json.add("rates", numbers);
        JsonObject answers = new JsonObject();
        for (Choice choice : Choice.values()) answers.addProperty(choice.id(), choice.values.get(get(choice)));
        json.add("choices", answers);
        return GSON.toJson(json);
    }

    /** Settings absent from the text keep the value of its preset; numbers out of range are brought back in range. */
    public static Profile fromJson(String text) {
        try {
            JsonObject json = GSON.fromJson(text, JsonObject.class);
            if (json == null) throw new JsonParseException("Empty profile");
            String name = json.has("preset") ? json.get("preset").getAsString() : Preset.CLASSIC.id();
            Draft draft = Preset.byId(name).draft();
            draft.preset = name;
            JsonObject toggles = json.has("toggles") ? json.getAsJsonObject("toggles") : new JsonObject();
            // the worlds made before this setting had the caves
            if (json.has("toggles") && !toggles.has(Toggle.FALLENDOR.id())) draft.put(Toggle.FALLENDOR, true);
            for (Toggle toggle : Toggle.values()) {
                if (toggles.has(toggle.id())) draft.put(toggle, toggles.get(toggle.id()).getAsBoolean());
            }
            JsonObject numbers = json.has("rates") ? json.getAsJsonObject("rates") : new JsonObject();
            for (Rate rate : Rate.values()) {
                if (numbers.has(rate.id())) draft.put(rate, numbers.get(rate.id()).getAsDouble());
            }
            JsonObject answers = json.has("choices") ? json.getAsJsonObject("choices") : new JsonObject();
            for (Choice choice : Choice.values()) {
                if (answers.has(choice.id())) draft.put(choice, Math.max(0, choice.values.indexOf(answers.get(choice.id()).getAsString())));
            }
            return draft.build();
        } catch (ClassCastException | IllegalStateException | NumberFormatException | UnsupportedOperationException e) {
            throw new JsonParseException("Invalid profile", e);
        }
    }

    /** A profile being edited. */
    public static final class Draft {
        public static final String CUSTOM = "custom";

        private String preset;
        private final Set<Toggle> disabled = EnumSet.noneOf(Toggle.class);
        private final Map<Rate, Double> rates = new EnumMap<>(Rate.class);
        private final Map<Choice, Integer> choices = new EnumMap<>(Choice.class);

        Draft(String preset) {
            this.preset = preset;
            for (Toggle toggle : Toggle.values()) put(toggle, toggle.onByDefault);
        }

        public String preset() {
            return preset;
        }

        public boolean is(Toggle toggle) {
            return !disabled.contains(toggle);
        }

        public double get(Rate rate) {
            return rates.getOrDefault(rate, 1.0D);
        }

        public int get(Choice choice) {
            return choices.getOrDefault(choice, 0);
        }

        Draft put(Choice choice, int value) {
            choices.put(choice, Math.floorMod(value, choice.values.size()));
            return this;
        }

        /** The version stays: how far the jobs go is not part of what makes it. */
        public void edit(Choice choice, int value) {
            put(choice, value);
        }

        Draft put(Toggle toggle, boolean on) {
            if (on) disabled.remove(toggle);
            else disabled.add(toggle);
            return this;
        }

        Draft put(Rate rate, double value) {
            rates.put(rate, rate.clamp(value));
            return this;
        }

        /** A change made by the player: the profile is no longer the preset it started from. */
        public void edit(Toggle toggle, boolean on) {
            put(toggle, on);
            preset = CUSTOM;
        }

        public void edit(Rate rate, double value) {
            put(rate, value);
            preset = CUSTOM;
        }

        public void load(Preset source) {
            Draft other = source.draft();
            preset = other.preset;
            disabled.clear();
            disabled.addAll(other.disabled);
            rates.clear();
            rates.putAll(other.rates);
        }

        public Profile build() {
            return new Profile(this);
        }
    }
}
