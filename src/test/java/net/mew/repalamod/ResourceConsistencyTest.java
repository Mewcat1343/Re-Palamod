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

    /** A line of the tables in ModBlocks and ModItems: "NAME = helper("id", ...". */
    private static final Pattern TABLE_LINE = Pattern.compile("RegistryObject<\\w+> \\w+ = (?:\\w+\\.)?\\w+\\(\"([a-z0-9_]+)\"");
    /** A line of the table of DecorBlocks: "helper("id");", with three more shapes when the name of the helper ends in "Set". */
    private static final Pattern DECOR_LINE = Pattern.compile("(?m)^ {8}[a-z]+(Set)?\\(\"([a-z0-9_]+)\"\\);$");
    private static final Pattern WOOD_SET = Pattern.compile("WoodSet\\.wood\\(\"(\\w+)\"\\)([^;]*);");
    private static final Pattern METAL_SET = Pattern.compile("MetalSet\\.register\\(\"(\\w+)\"");
    private static final Pattern TAG_KEY = Pattern.compile(
            "(ItemTags\\.create|BlockTags\\.create|TagKey\\.create)\\(([^;]*?)RepalamodMod\\.id\\(\"([^\"]+)\"\\)");
    private static final Pattern TRANSLATABLE = Pattern.compile("translatable\\(\"([^\"]+)\"\\s*[,)]");

    /** Fluid blocks are never dropped, so they need no loot table. */
    private static final Set<String> FLUIDS = Set.of("angelic_water", "sulfuric_water");
    /** Never dropped either, or with more than a table can say. */
    private static final Set<String> UNBREAKABLE = Set.of("vault", "metal_portal", "event_block", "glue", "extractor");
    private static final Set<String> BLOCKS = new TreeSet<>();
    private static final Set<String> ITEMS = new TreeSet<>();

    @BeforeAll
    static void readRegistries() throws IOException {
        String blockSource = Files.readString(JAVA.resolve("registry/ModBlocks.java"));
        TABLE_LINE.matcher(blockSource).results().forEach(line -> BLOCKS.add(line.group(1)));
        METAL_SET.matcher(blockSource).results().forEach(set -> {
            for (String shape : List.of("block", "stairs", "slab")) BLOCKS.add(set.group(1) + "_" + shape);
        });
        WOOD_SET.matcher(blockSource).results().forEach(set -> {
            String name = set.group(1);
            for (String shape : List.of("log", "wood", "planks", "stairs", "slab", "fence", "fencegate", "pressure_plate", "button")) {
                BLOCKS.add(name + "_" + shape);
            }
            // the joinery of every wood
            for (String shape : List.of("door", "trapdoor", "sign", "wall_sign")) BLOCKS.add(name + "_" + shape);
            ITEMS.add(name + "_boat");
            ITEMS.add(name + "_chest_boat");
            BLOCKS.add("stripped_" + name + "_log");
            BLOCKS.add("stripped_" + name + "_wood");
            if (set.group(2).contains(".leaves(")) BLOCKS.add(name + "_leaves");
            if (set.group(2).contains(".shiny()")) {
                BLOCKS.add("shiny_" + name + "_log");
                BLOCKS.add("shiny_" + name + "_wood");
            }
        });
        DECOR_LINE.matcher(Files.readString(JAVA.resolve("registry/DecorBlocks.java"))).results().forEach(line -> {
            BLOCKS.add(line.group(2));
            if (line.group(1) != null) for (String shape : List.of("slab", "stairs", "wall")) BLOCKS.add(line.group(2) + "_" + shape);
        });
        ITEMS.addAll(BLOCKS);
        // the pots are named after the constants of their plants and have no item
        var pots = Pattern.compile("POTTED = pots\\(([^)]*)\\)").matcher(blockSource);
        if (pots.find()) for (String plant : pots.group(1).split(",\\s*")) BLOCKS.add("potted_" + plant.toLowerCase(java.util.Locale.ROOT));
        ITEMS.removeAll(FLUIDS);
        ITEMS.removeAll(Set.of("metal_portal", "event_block", "tapped_log", "glue"));
        ITEMS.removeIf(id -> id.endsWith("_wall_sign")); // the item of the standing one
        ITEMS.removeIf(id -> id.endsWith("_crop")); // planted with their seeds
        for (String source : List.of("registry/ModItems.java")) {
            TABLE_LINE.matcher(Files.readString(JAVA.resolve(source))).results().forEach(line -> ITEMS.add(line.group(1)));
        }

        for (String guardian : List.of("manelios", "nimbria", "talikus", "vitalys")) for (String tier : List.of("", "_reinforced", "_legendary")) {
            for (String piece : List.of("helmet", "chestplate", "leggings", "boots", "sword")) ITEMS.add(guardian + tier + "_" + piece);
        }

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
            if (!FLUIDS.contains(id) && !UNBREAKABLE.contains(id) && !id.endsWith("_wall_sign")) {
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
                    // the name of another loot table has a folder
                    if (item && value.startsWith(MOD + ":") && value.contains("/")) {
                        require(errors, MOD_DATA.resolve("loot_tables/" + strip(value) + ".json"), relative(file) + " -> " + value);
                    } else if (item && value.startsWith(MOD + ":") && !ITEMS.contains(strip(value))) {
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

    /** The vanilla "ore" feature never places a vein of 1 or 2 blocks: such ores need "scattered_ore". */
    @Test
    void everyOreVeinCanAppear() throws IOException {
        Set<String> tooSmall = new TreeSet<>();
        try (Stream<Path> files = Files.list(MOD_DATA.resolve("worldgen/configured_feature"))) {
            for (Path file : files.toList()) {
                JsonObject feature = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (feature.get("type").getAsString().equals("minecraft:ore") && feature.getAsJsonObject("config").get("size").getAsInt() < 3) {
                    tooSmall.add(file.getFileName().toString());
                }
            }
        }
        if (!tooSmall.isEmpty()) fail("Ores that never generate: " + tooSmall);
    }

    @Test
    void translationKeysUsedInCodeExist() throws IOException {
        Set<String> errors = new TreeSet<>();
        JsonObject lang = lang();
        for (Path file : javaFiles()) {
            Matcher key = TRANSLATABLE.matcher(Files.readString(file));
            while (key.find()) {
                // Minecraft translates its own keys.
                if (!key.group(1).endsWith(".") && !key.group(1).contains(".minecraft.") && !key.group(1).equals("record.nowPlaying") && !lang.has(key.group(1))) {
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
                if (!known.contains(id) && !id.matches(".*_(pulling_\\d|cast|charged|on|full)")) errors.add(relative(file));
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
