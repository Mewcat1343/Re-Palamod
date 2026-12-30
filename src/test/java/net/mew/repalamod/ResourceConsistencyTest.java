package net.mew.repalamod;

import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Cross-checks the ids registered in code against the JSON resources, without starting the game.
 * Only the "repalamod" namespace is checked: vanilla and other mods' files are not on disk here.
 */
class ResourceConsistencyTest {
    private static final String MOD = "repalamod";
    private static final Path JAVA = Path.of("src/main/java/net/mew/repalamod");
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path ASSETS = RESOURCES.resolve("assets/" + MOD);
    private static final Path DATA = RESOURCES.resolve("data");
    private static final Path MOD_DATA = DATA.resolve(MOD);

    private static final Pattern REGISTER = Pattern.compile("(\\w+)\\s*=\\s*REGISTRY\\.register\\(\\s*\"([^\"]+)\"");
    private static final Pattern BLOCK_ITEM = Pattern.compile("=\\s*block\\(\\s*RepalamodModBlocks\\.(\\w+)");
    private static final Pattern TAG_KEY = Pattern.compile(
            "(ItemTags\\.create|BlockTags\\.create|TagKey\\.create)\\(([^;]*?)new ResourceLocation\\(\"" + MOD + "\",\\s*\"([^\"]+)\"\\)");
    private static final Pattern TRANSLATABLE = Pattern.compile("translatable\\(\"([^\"]+)\"\\s*[,)]");

    /** Fluid blocks are never dropped, so they need no loot table. */
    private static final Set<String> FLUIDS = Set.of("angelic_water", "sulfuric_water");
    private static final Set<String> BLOCKS = new TreeSet<>();
    private static final Set<String> ITEMS = new TreeSet<>();

    @BeforeAll
    static void readRegistries() throws IOException {
        Map<String, String> blockIds = new HashMap<>();
        Matcher blocks = REGISTER.matcher(Files.readString(JAVA.resolve("init/RepalamodModBlocks.java")));
        while (blocks.find()) blockIds.put(blocks.group(1), blocks.group(2));
        BLOCKS.addAll(blockIds.values());

        String itemSource = Files.readString(JAVA.resolve("init/RepalamodModItems.java"));
        Matcher items = REGISTER.matcher(itemSource);
        while (items.find()) ITEMS.add(items.group(2));
        Matcher blockItems = BLOCK_ITEM.matcher(itemSource);
        while (blockItems.find()) ITEMS.add(blockIds.get(blockItems.group(1)));

        if (BLOCKS.size() < 100 || ITEMS.size() < 300) {
            fail("Registries not parsed: " + BLOCKS.size() + " blocks, " + ITEMS.size() + " items");
        }
    }

    @Test
    void everyJsonFileIsValid() throws IOException {
        Set<String> errors = new TreeSet<>();
        for (Path file : jsonFiles(RESOURCES)) {
            if (parse(file) == null) errors.add(relative(file));
        }
        report("invalid JSON files", errors);
    }

    @Test
    void everyBlockHasBlockstateLootAndName() throws IOException {
        Set<String> errors = new TreeSet<>();
        JsonObject lang = lang();
        for (String id : BLOCKS) {
            require(errors, ASSETS.resolve("blockstates/" + id + ".json"), id + ": blockstate");
            if (!FLUIDS.contains(id)) {
                require(errors, MOD_DATA.resolve("loot_tables/blocks/" + id + ".json"), id + ": loot table");
            }
            if (!lang.has("block." + MOD + "." + id)) errors.add(id + ": name in en_us");
        }
        report("missing block resources", errors);
    }

    @Test
    void everyItemHasModelAndName() throws IOException {
        Set<String> errors = new TreeSet<>();
        JsonObject lang = lang();
        for (String id : ITEMS) {
            require(errors, ASSETS.resolve("models/item/" + id + ".json"), id + ": item model");
            if (!lang.has("item." + MOD + "." + id) && !lang.has("block." + MOD + "." + id)) {
                errors.add(id + ": name in en_us");
            }
        }
        report("missing item resources", errors);
    }

    @Test
    void noResourceForUnknownIds() throws IOException {
        Set<String> errors = new TreeSet<>();
        orphans(errors, ASSETS.resolve("blockstates"), BLOCKS);
        orphans(errors, ASSETS.resolve("models/item"), ITEMS);
        orphans(errors, MOD_DATA.resolve("loot_tables/blocks"), BLOCKS);
        report("resources whose id is not registered", errors);
    }

    @Test
    void modelsAndTexturesExist() throws IOException {
        Set<String> errors = new TreeSet<>();
        for (Path file : jsonFiles(ASSETS.resolve("blockstates"))) {
            walk(parse(file), (key, value) -> {
                if (key.equals("model")) requireAsset(errors, file, value, "models/", ".json");
            });
        }
        for (Path file : jsonFiles(ASSETS.resolve("models"))) {
            if (!(parse(file) instanceof JsonObject model)) continue;
            if (model.has("parent")) requireAsset(errors, file, model.get("parent").getAsString(), "models/", ".json");
            if (model.get("textures") instanceof JsonObject textures) {
                for (Map.Entry<String, JsonElement> texture : textures.entrySet()) {
                    requireAsset(errors, file, texture.getValue().getAsString(), "textures/", ".png");
                }
            }
        }
        for (Path file : jsonFiles(ASSETS.resolve("font"))) {
            walk(parse(file), (key, value) -> {
                if (key.equals("file")) requireAsset(errors, file, value, value.endsWith(".ttf") ? "font/" : "textures/", "");
            });
        }
        report("missing models, textures or fonts", errors);
    }

    /** One unknown required entry makes the game drop the whole tag, vanilla entries included. */
    @Test
    void tagsOnlyReferToKnownIds() throws IOException {
        Set<String> errors = new TreeSet<>();
        for (Path file : jsonFiles(DATA)) {
            String path = relative(file);
            Matcher tag = Pattern.compile("^data/[^/]+/tags/(blocks|items)/").matcher(path);
            if (!tag.find() || !(parse(file) instanceof JsonObject json)) continue;
            Set<String> known = tag.group(1).equals("blocks") ? BLOCKS : ITEMS;
            for (JsonElement entry : json.getAsJsonArray("values")) {
                String id = entry instanceof JsonObject object ? object.get("id").getAsString() : entry.getAsString();
                if (id.startsWith("#" + MOD + ":")) {
                    require(errors, MOD_DATA.resolve("tags/" + tag.group(1) + "/" + id.substring(MOD.length() + 2) + ".json"),
                            path + " -> " + id);
                } else if (id.startsWith(MOD + ":") && !known.contains(strip(id))) {
                    errors.add(path + " -> " + id);
                }
            }
        }
        report("unknown tag entries", errors);
    }

    @Test
    void tagsUsedInCodeExist() throws IOException {
        Set<String> errors = new TreeSet<>();
        for (Path file : javaFiles()) {
            Matcher tag = TAG_KEY.matcher(Files.readString(file));
            while (tag.find()) {
                boolean block = tag.group(1).startsWith("BlockTags") || tag.group(2).contains("Registries.BLOCK");
                String path = "tags/" + (block ? "blocks/" : "items/") + tag.group(3) + ".json";
                require(errors, MOD_DATA.resolve(path), file.getFileName() + " -> " + path);
            }
        }
        report("tags used in code but not defined", errors);
    }

    @Test
    void recipesAndLootOnlyReferToKnownItems() throws IOException {
        Set<String> errors = new TreeSet<>();
        for (String folder : List.of("recipes", "loot_tables")) {
            for (Path file : jsonFiles(MOD_DATA.resolve(folder))) {
                walk(parse(file), (key, value) -> {
                    boolean item = key.equals("item") || key.equals("result") || key.equals("name");
                    if (item && value.startsWith(MOD + ":") && !ITEMS.contains(strip(value))) {
                        errors.add(relative(file) + " -> " + value);
                    }
                });
            }
        }
        report("unknown items in recipes or loot tables", errors);
    }

    /** ItemPredicate reads "items" as an array; a plain string makes the advancement fail to load. */
    @Test
    void advancementItemsAreArrays() throws IOException {
        Set<String> errors = new TreeSet<>();
        for (Path file : jsonFiles(MOD_DATA.resolve("advancements"))) {
            walk(parse(file), (key, value) -> {
                if (key.equals("items")) errors.add(relative(file) + " -> " + value);
            });
        }
        report("advancements with \"items\" as a string", errors);
    }

    @Test
    void globalLootModifiersExist() throws IOException {
        Set<String> errors = new TreeSet<>();
        JsonElement list = parse(DATA.resolve("forge/loot_modifiers/global_loot_modifiers.json"));
        for (JsonElement entry : list.getAsJsonObject().getAsJsonArray("entries")) {
            String[] id = entry.getAsString().split(":");
            require(errors, DATA.resolve(id[0] + "/loot_modifiers/" + id[1] + ".json"), entry.getAsString());
        }
        report("missing global loot modifiers", errors);
    }

    @Test
    void translationKeysUsedInCodeExist() throws IOException {
        Set<String> errors = new TreeSet<>();
        JsonObject lang = lang();
        for (Path file : javaFiles()) {
            Matcher key = TRANSLATABLE.matcher(Files.readString(file));
            while (key.find()) {
                if (!key.group(1).endsWith(".") && !lang.has(key.group(1))) {
                    errors.add(file.getFileName() + " -> " + key.group(1));
                }
            }
        }
        report("translation keys missing from en_us", errors);
    }

    private static void report(String what, Set<String> errors) {
        if (!errors.isEmpty()) fail(errors.size() + " " + what + ":\n  " + String.join("\n  ", errors));
    }

    private static void require(Set<String> errors, Path file, String message) {
        if (!Files.exists(file)) errors.add(message);
    }

    private static void requireAsset(Set<String> errors, Path source, String id, String folder, String extension) {
        if (id.startsWith(MOD + ":")) {
            require(errors, ASSETS.resolve(folder + strip(id) + extension), relative(source) + " -> " + id);
        }
    }

    private static void orphans(Set<String> errors, Path folder, Set<String> known) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            files.filter(file -> file.toString().endsWith(".json")).forEach(file -> {
                String id = file.getFileName().toString().replace(".json", "");
                // Extra item models such as "bow_pulling_0" are referenced by overrides, not registered.
                if (!known.contains(id) && !id.matches(".*_(pulling_\\d|cast|charged)")) errors.add(relative(file));
            });
        }
    }

    private static void walk(JsonElement element, BiConsumer<String, String> onString) {
        if (element instanceof JsonObject object) {
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                if (entry.getValue() instanceof JsonPrimitive primitive && primitive.isString()) {
                    onString.accept(entry.getKey(), primitive.getAsString());
                } else {
                    walk(entry.getValue(), onString);
                }
            }
        } else if (element instanceof JsonArray array) {
            array.forEach(child -> walk(child, onString));
        }
    }

    private static JsonObject lang() throws IOException {
        return parse(ASSETS.resolve("lang/en_us.json")).getAsJsonObject();
    }

    private static JsonElement parse(Path file) {
        try {
            JsonElement json = JsonParser.parseString(Files.readString(file));
            return json.isJsonNull() ? null : json;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static List<Path> jsonFiles(Path root) throws IOException {
        return files(root, ".json");
    }

    private static List<Path> javaFiles() throws IOException {
        return files(JAVA, ".java");
    }

    private static List<Path> files(Path root, String extension) throws IOException {
        if (!Files.exists(root)) return List.of();
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(file -> file.toString().endsWith(extension)).sorted().toList();
        }
    }

    private static String relative(Path file) {
        return RESOURCES.relativize(file).toString().replace('\\', '/');
    }

    private static String strip(String id) {
        return id.substring(id.indexOf(':') + 1);
    }
}
