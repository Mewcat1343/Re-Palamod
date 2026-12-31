package net.mew.repalamod.content.golem;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.faction.FactionEvents;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The stone that keeps a golem, the golem that fits in a pocket, and what their owner gives them. */
public final class GolemItems {
    private static final String GOLEM = "Golem", DEATH = "Death", PLAYERS = "players", NAME = "golemName";
    public static final int MAX_NAME = 32, MAX_PLAYERS = 60;
    /** Opens the window that writes a name, on the client. */
    public static Consumer<String> onRename = name -> {};

    private GolemItems() {}

    /** The golem of a stone or of a mini golem, null when there is none. */
    @Nullable
    public static GolemSheet read(ItemStack stack) {
        return stack.getTagElement(GOLEM) == null ? null : GolemSheet.load(stack.getTagElement(GOLEM));
    }

    public static ItemStack write(ItemStack stack, GolemSheet sheet) {
        stack.addTagElement(GOLEM, sheet.save());
        return stack;
    }

    static ItemStack soul(GolemSheet sheet, Component killer, BlockPos pos) {
        ItemStack stone = write(new ItemStack(ModItems.GUARDIAN_STONE.get()), sheet);
        CompoundTag death = new CompoundTag();
        death.putString("Killer", Component.Serializer.toJson(killer));
        death.putIntArray("Pos", new int[] {pos.getX(), pos.getY(), pos.getZ()});
        stone.addTagElement(DEATH, death);
        return stone;
    }

    private static void describe(GolemSheet sheet, List<Component> lines) {
        if (!sheet.name().isEmpty()) lines.add(Component.literal(sheet.name()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("golem.repalamod.level", sheet.level, GolemSheet.MAX_LEVEL).withStyle(ChatFormatting.GRAY));
        if (!sheet.ownerName.isEmpty()) lines.add(Component.translatable("golem.repalamod.owner", sheet.ownerName).withStyle(ChatFormatting.GRAY));
    }

    public static List<String> names(ItemStack whitelist) {
        List<String> names = new ArrayList<>();
        if (whitelist.hasTag()) for (Tag name : whitelist.getTag().getList(PLAYERS, Tag.TAG_STRING)) names.add(name.getAsString());
        return names;
    }

    static void setNames(ItemStack whitelist, List<String> names) {
        ListTag list = new ListTag();
        names.forEach(name -> list.add(StringTag.valueOf(name)));
        whitelist.addTagElement(PLAYERS, list);
    }

    public static String name(ItemStack renamer) {
        return renamer.hasTag() ? renamer.getTag().getString(NAME) : "";
    }

    static void setName(ItemStack renamer, String name) {
        String clean = name.replace("§", "").strip();
        if (clean.isEmpty()) renamer.removeTagKey(NAME);
        else renamer.getOrCreateTag().putString(NAME, clean.substring(0, Math.min(MAX_NAME, clean.length())));
    }

    /** Brings a golem to life in the guardian block, new or with the soul of one that died. */
    public static class Stone extends Item {
        public Stone(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return read(stack) != null;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            GolemSheet sheet = read(stack);
            if (sheet == null) return;
            describe(sheet, lines);
            CompoundTag death = stack.getTagElement(DEATH);
            if (death == null) return;
            Component killer = Component.Serializer.fromJson(death.getString("Killer"));
            int[] pos = death.getIntArray("Pos");
            if (killer != null) lines.add(Component.translatable("golem.repalamod.killed_by", killer).withStyle(ChatFormatting.DARK_GRAY));
            if (pos.length == 3) lines.add(Component.translatable("golem.repalamod.killed_at", pos[0], pos[1], pos[2]).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** A golem to carry: put on the ground it is a real one again. */
    public static class Mini extends Item {
        public Mini(Properties properties) {
            super(properties.stacksTo(1));
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            GolemSheet sheet = read(context.getItemInHand());
            if (sheet == null) return InteractionResult.PASS;
            if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            BlockPos pos = level.getBlockState(context.getClickedPos()).canBeReplaced() ? context.getClickedPos() : context.getClickedPos().relative(context.getClickedFace());
            if (!Profiles.server().is(Toggle.GOLEMS)) return Golems.say(player, "message.repalamod.disabled");
            if (!FactionEvents.mayBuild(player, level, pos)) return InteractionResult.FAIL;
            if (!Golems.hasRoom(level, pos, sheet)) return Golems.say(player, "golem.repalamod.crowded");
            if (Golems.raise(level, pos, sheet, player, true) == null) return Golems.say(player, "golem.repalamod.narrow");
            if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }

        @Override
        public boolean isBarVisible(ItemStack stack) {
            GolemSheet sheet = read(stack);
            return sheet != null && sheet.durability < GolemSheet.DURABILITY;
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            GolemSheet sheet = read(stack);
            return sheet == null ? 13 : Math.round(13.0F * sheet.durability / GolemSheet.DURABILITY);
        }

        @Override
        public int getBarColor(ItemStack stack) {
            return net.minecraft.util.Mth.hsvToRgb(getBarWidth(stack) / 39.0F, 1, 1);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            GolemSheet sheet = read(stack);
            if (sheet == null) {
                lines.add(Component.translatable("golem.repalamod.no_soul").withStyle(ChatFormatting.GRAY));
                return;
            }
            describe(sheet, lines);
            lines.add(Component.translatable("golem.repalamod.durability", sheet.durability, GolemSheet.DURABILITY).withStyle(ChatFormatting.GRAY));
            if (sheet.best() != null) lines.add(sheet.best().skill.title().copy().withStyle(ChatFormatting.GREEN));
        }
    }

    /** The names the golem leaves alone, written with /whitelistgolem. */
    public static class Whitelist extends Item {
        public Whitelist(Properties properties) {
            super(properties.stacksTo(1));
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            List<String> names = names(stack);
            lines.add(Component.translatable(names.isEmpty() ? "golem.repalamod.list.empty" : "golem.repalamod.list", String.join(", ", names)).withStyle(ChatFormatting.GRAY));
        }
    }

    public static class Renamer extends Item {
        public Renamer(Properties properties) {
            super(properties.stacksTo(1));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
            if (level.isClientSide) onRename.accept(name(stack));
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            if (!name(stack).isEmpty()) lines.add(Component.literal(name(stack)).withStyle(ChatFormatting.GOLD));
        }
    }

    /** Never wears out: it comes back from the crafting table. */
    public static class Wrench extends Item {
        public Wrench(Properties properties) {
            super(properties.stacksTo(1));
        }

        @Override
        public boolean hasCraftingRemainingItem(ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack getCraftingRemainingItem(ItemStack stack) {
            return stack.copyWithCount(1);
        }

        /** Sixty-four blocks of the metal that wore the golem out. */
        static void repair(ServerPlayer player, GolemEntity golem) {
            GolemMetal metal = golem.sheet().broken();
            if (metal == null) return;
            if (!player.getAbilities().instabuild) {
                if (player.getInventory().countItem(metal.block()) < 64) {
                    player.displayClientMessage(Component.translatable("golem.repalamod.repair", 64, new ItemStack(metal.block()).getHoverName()).withStyle(ChatFormatting.RED), true);
                    return;
                }
                player.getInventory().clearOrCountMatchingItems(stack -> stack.is(metal.block()), 64, player.inventoryMenu.getCraftSlots());
            }
            golem.sheet().wear[metal.ordinal()] = 0;
            golem.changed();
            golem.level().playSound(null, golem, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1, 1);
        }
    }

    /** A skin, a hat or particles, for one of the last three places of the golem. */
    public static class Cosmetic extends Item {
        public final int slot;
        public final String look;

        public Cosmetic(Properties properties, int slot, String look) {
            super(properties.stacksTo(1));
            this.slot = slot;
            this.look = look;
        }

        public ResourceLocation texture() {
            return RepalamodMod.id("textures/entity/golem/" + look + ".png");
        }

        @Nullable
        public static Cosmetic of(GolemSheet sheet, int slot) {
            return sheet.gear.get(slot).getItem() instanceof Cosmetic cosmetic && cosmetic.slot == slot ? cosmetic : null;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("golem.repalamod.cosmetic").withStyle(ChatFormatting.GRAY));
        }
    }
}
