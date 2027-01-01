package net.mew.repalamod.client.hub;

import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** What the mod is about, topic by topic: only those the world allows. The texts are often those of JEI. */
public class GuideScreen extends HubScreen {
    private static final int LIST_X = 22, LIST_W = 104, TOP = 42, ROW = 17, ROWS = 9, TEXT_X = 134, LINES = 15;

    private record Topic(String id, String text, @Nullable Toggle toggle, Supplier<? extends ItemLike> icon) {
        private Component title() {
            return Component.translatable("guide.repalamod." + id);
        }
    }

    private static Topic own(String id, @Nullable Toggle toggle, Supplier<? extends ItemLike> icon) {
        return new Topic(id, "guide.repalamod." + id + ".text", toggle, icon);
    }

    private static Topic jei(String id, @Nullable Toggle toggle, Supplier<? extends ItemLike> icon) {
        return new Topic(id, "jei.repalamod.info." + id, toggle, icon);
    }

    private static final List<Topic> TOPICS = List.of(
            own("start", null, ModItems.PALADIUM_INGOT), own("tools", Toggle.TOOL_MODIFIERS, ModBlocks.GRINDER_BLOCK), own("machines", Toggle.MACHINES, ModBlocks.PALAMACHINE),
            own("jobs", Toggle.JOBS, () -> Items.IRON_PICKAXE), own("quests", Toggle.QUESTS, () -> Items.WRITABLE_BOOK), own("pass", Toggle.SEASON_PASS, () -> Items.NETHER_STAR), own("factions", Toggle.FACTIONS, () -> Items.SHIELD), own("economy", Toggle.ECONOMY, () -> Items.EMERALD),
            jei("mining_world", Toggle.MINING_WORLD, ModBlocks.MINING_GATE), jei("corruption", Toggle.CORRUPTION, ModBlocks.CORRUPTED_BLOCK), jei("cauldron", Toggle.MACHINES, ModBlocks.CAULDRON_CORE), jei("fertility_totem", null, ModBlocks.FERTILITY_TOTEM), own("events", Toggle.WORLD_EVENTS, () -> Items.FIREWORK_ROCKET), jei("vault", null, ModBlocks.VAULT), jei("guardians", Toggle.EXPEDITIONS, ModItems.MANELIOS_KEY),
            jei("expedition", Toggle.EXPEDITIONS, ModBlocks.EXPEDITION_GATE), jei("runes", Toggle.RUNES, ModItems.EPIC_RUNE), jei("contracts", Toggle.CONTRACTS, ModItems.SCROLL),
            jei("pets", Toggle.PETS, ModItems.PET_SNACK), jei("mounts", Toggle.MOUNTS, ModBlocks.BARN_MANAGER), jei("golem", Toggle.GOLEMS, ModItems.GUARDIAN_STONE), jei("guardian_box", Toggle.GOLEMS, ModBlocks.GUARDIAN_BOX_BLOCK), jei("caves", Toggle.FALLENDOR, ModItems.GAS_MASK), jei("god_pickaxe", Toggle.LEGENDARY_GEAR, ModItems.GOD_PICKAXE), jei("portals", Toggle.PORTALS, ModItems.PORTAL_KEY),
            jei("safes", null, ModBlocks.SAFE), jei("elevator", null, ModBlocks.ELEVATOR), own("travel", Toggle.TRAVEL, () -> Items.ENDER_PEARL), own("clicker", Toggle.CLICKER, ModBlocks.PALADIUM_ORE));

    private static String chosen = "start";
    private int scroll, line;

    public GuideScreen() {
        super(Hub.Page.GUIDE);
    }

    private static List<Topic> topics() {
        return TOPICS.stream().filter(topic -> topic.toggle == null || Profiles.current().is(topic.toggle)).toList();
    }

    private static Topic topic() {
        return topics().stream().filter(topic -> topic.id.equals(chosen)).findFirst().orElse(TOPICS.get(0));
    }

    private List<FormattedCharSequence> lines() {
        return font.split(Component.translatable(topic().text), WIDTH - TEXT_X - 34);
    }

    @Override
    protected void content(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partialTick) {
        List<Topic> topics = topics();
        for (int i = scroll; i < Math.min(topics.size(), scroll + ROWS); i++) {
            Topic topic = topics.get(i);
            int top = y + TOP + (i - scroll) * ROW;
            boolean on = topic == topic();
            g.fill(x + LIST_X, top, x + LIST_X + LIST_W, top + ROW - 1, on ? PaladiumGui.RED : PaladiumGui.inside(mouseX, mouseY, x + LIST_X, top, LIST_W, ROW - 1) ? PaladiumGui.DIM : PaladiumGui.PANEL);
            g.pose().pushPose();
            g.pose().translate(x + LIST_X + 3, top + 2, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.renderItem(new ItemStack(topic.icon.get()), 0, 0);
            g.pose().popPose();
            g.drawString(font, font.plainSubstrByWidth(topic.title().getString(), LIST_W - 22), x + LIST_X + 19, top + 4, PaladiumGui.WHITE, false);
        }
        bar(g, x + LIST_X + LIST_W + 2, y + TOP, ROWS * ROW - 1, scroll, ROWS, topics.size());

        int w = WIDTH - TEXT_X - 20;
        g.fill(x + TEXT_X, y + TOP, x + TEXT_X + w, y + TOP + ROWS * ROW - 1, PaladiumGui.PANEL);
        PaladiumGui.outline(g, x + TEXT_X, y + TOP, w, ROWS * ROW - 1, PaladiumGui.EDGE);
        List<FormattedCharSequence> lines = lines();
        for (int i = line; i < Math.min(lines.size(), line + LINES); i++) g.drawString(font, lines.get(i), x + TEXT_X + 6, y + TOP + 6 + (i - line) * 9 + (i - line) / 2, 0xFFD5D5DC, false);
        bar(g, x + TEXT_X + w - 4, y + TOP + 2, ROWS * ROW - 5, line, LINES, lines.size());
    }

    private static void bar(GuiGraphics g, int x, int y, int h, int first, int seen, int all) {
        if (all <= seen) return;
        g.fill(x, y, x + 2, y + h, PaladiumGui.SLOT);
        g.fill(x, y + h * first / all, x + 2, y + h * (first + seen) / all, PaladiumGui.SLOT_EDGE);
    }

    @Override
    protected boolean press(int x, int y, double mouseX, double mouseY) {
        if (!PaladiumGui.inside(mouseX, mouseY, x + LIST_X, y + TOP, LIST_W, ROWS * ROW)) return false;
        int i = scroll + (int) (mouseY - y - TOP) / ROW;
        if (i >= topics().size()) return false;
        chosen = topics().get(i).id;
        line = 0;
        return true;
    }

    @Override
    protected void wheel(double mouseX, double mouseY, int way) {
        if (mouseX < left() + TEXT_X - 4) scroll = Math.max(0, Math.min(Math.max(0, topics().size() - ROWS), scroll + way));
        else line = Math.max(0, Math.min(Math.max(0, lines().size() - LINES), line + 2 * way));
    }
}
